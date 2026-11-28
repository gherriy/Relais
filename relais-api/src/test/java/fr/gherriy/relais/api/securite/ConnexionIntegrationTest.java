package fr.gherriy.relais.api.securite;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;

import javax.crypto.spec.SecretKeySpec;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.jayway.jsonpath.JsonPath;

import fr.gherriy.relais.api.TestcontainersConfiguration;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class ConnexionIntegrationTest {

    private static final String MOT_DE_PASSE = "motdepasse-solide";

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Test
    void doitSeConnecterPuisConsulterSonCompte() throws Exception {
        String email = emailUnique();
        String compteId = inscrire(email);

        String jeton = connecter(email);
        MvcTestResult resultat = consulterCompte(jeton);

        assertThat(resultat).hasStatus(HttpStatus.OK);
        assertThat(resultat).bodyJson().extractingPath("$.id").isEqualTo(compteId);
        assertThat(resultat).bodyJson().extractingPath("$.email").isEqualTo(email);
    }

    @Test
    void chaqueCompteNeDoitVoirQueSesPropresDonnees() throws Exception {
        String emailA = emailUnique();
        String emailB = emailUnique();
        String compteA = inscrire(emailA);
        String compteB = inscrire(emailB);

        MvcTestResult vueDeA = consulterCompte(connecter(emailA));
        MvcTestResult vueDeB = consulterCompte(connecter(emailB));

        assertThat(vueDeA).bodyJson().extractingPath("$.id").isEqualTo(compteA);
        assertThat(vueDeB).bodyJson().extractingPath("$.id").isEqualTo(compteB);
    }

    @Test
    void doitRefuserUnMauvaisMotDePasseEtUnEmailInconnuDeLaMemeFacon() throws Exception {
        String email = emailUnique();
        inscrire(email);

        MvcTestResult mauvaisMotDePasse = tenterConnexion(email, "mauvais-mot-de-passe");
        MvcTestResult emailInconnu = tenterConnexion(emailUnique(), "mauvais-mot-de-passe");

        assertThat(mauvaisMotDePasse).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(emailInconnu).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(corps(mauvaisMotDePasse)).isEqualTo(corps(emailInconnu));
    }

    @Test
    void doitRefuserUnJetonExpire() throws Exception {
        String compteId = inscrire(emailUnique());
        Instant ilYaDeuxHeures = Instant.now().minusSeconds(7200);
        JwtClaimsSet contenu = JwtClaimsSet.builder()
                .subject(compteId)
                .issuedAt(ilYaDeuxHeures)
                .expiresAt(ilYaDeuxHeures.plusSeconds(3600))
                .build();

        String jetonExpire = signer(jwtEncoder, contenu);

        assertThat(consulterCompte(jetonExpire)).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void doitRefuserUnJetonSigneAvecUnAutreSecret() throws Exception {
        String compteId = inscrire(emailUnique());
        JwtEncoder encodeurPirate = NimbusJwtEncoder.withSecretKey(new SecretKeySpec(
                "un-secret-qui-n-est-pas-celui-de-relais-123".getBytes(StandardCharsets.UTF_8), "HmacSHA256"))
                .build();
        JwtClaimsSet contenu = JwtClaimsSet.builder()
                .subject(compteId)
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(3600))
                .build();

        String jetonPirate = signer(encodeurPirate, contenu);

        assertThat(consulterCompte(jetonPirate)).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    private String inscrire(String email) throws Exception {
        MvcTestResult resultat = mvc.post().uri("/auth/inscription")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"nomProjet": "Projet test", "email": "%s", "motDePasse": "%s"}
                        """.formatted(email, MOT_DE_PASSE))
                .exchange();
        assertThat(resultat).hasStatus(HttpStatus.CREATED);
        return JsonPath.read(corps(resultat), "$.compteId");
    }

    private String connecter(String email) throws Exception {
        MvcTestResult resultat = tenterConnexion(email, MOT_DE_PASSE);
        assertThat(resultat).hasStatus(HttpStatus.OK);
        return JsonPath.read(corps(resultat), "$.jeton");
    }

    private MvcTestResult tenterConnexion(String email, String motDePasse) {
        return mvc.post().uri("/auth/connexion")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "%s", "motDePasse": "%s"}
                        """.formatted(email, motDePasse))
                .exchange();
    }

    private MvcTestResult consulterCompte(String jeton) {
        return mvc.get().uri("/dashboard/compte")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + jeton)
                .exchange();
    }

    private static String signer(JwtEncoder encodeur, JwtClaimsSet contenu) {
        JwsHeader entete = JwsHeader.with(MacAlgorithm.HS256).build();
        return encodeur.encode(JwtEncoderParameters.from(entete, contenu)).getTokenValue();
    }

    private static String corps(MvcTestResult resultat) throws Exception {
        return resultat.getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private static String emailUnique() {
        return "dev-" + UUID.randomUUID() + "@exemple.fr";
    }
}
