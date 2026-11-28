package fr.gherriy.relais.api.cleapi;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.jayway.jsonpath.JsonPath;

import fr.gherriy.relais.api.TestcontainersConfiguration;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class CleApiIntegrationTest {

    private static final String MOT_DE_PASSE = "motdepasse-solide";

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private JdbcClient jdbc;

    @Test
    void doitCreerUneCleDeProductionEnNeStockantQueSonPrefixeEtSonHash() throws Exception {
        String jeton = inscrireEtConnecter();

        MvcTestResult resultat = creerCle(jeton, "Site web", "LIVE");

        assertThat(resultat).hasStatus(HttpStatus.CREATED);
        String cleId = JsonPath.read(corps(resultat), "$.id");
        String valeur = JsonPath.read(corps(resultat), "$.cle");
        assertThat(valeur).startsWith("rl_live_");

        Map<String, Object> ligne = jdbc.sql("SELECT environnement, prefixe, hash FROM cle_api WHERE id = ?")
                .param(UUID.fromString(cleId))
                .query().singleRow();
        assertThat(ligne.get("environnement")).isEqualTo("LIVE");
        assertThat(valeur).startsWith((String) ligne.get("prefixe"));
        assertThat(ligne.get("hash")).isEqualTo(sha256(valeur));
    }

    @Test
    void doitListerSesClesDeLaPlusRecenteALaPlusAncienneSansLeurValeur() throws Exception {
        String jeton = inscrireEtConnecter();
        creerCle(jeton, "Site web", "LIVE");

        MvcTestResult resultat = mvc.get().uri("/dashboard/cles").header(HttpHeaders.AUTHORIZATION, bearer(jeton))
                .exchange();

        assertThat(resultat).hasStatus(HttpStatus.OK);
        List<String> noms = JsonPath.read(corps(resultat), "$.contenu[*].nom");
        assertThat(noms).containsExactly("Site web", "Clé de test");
        assertThat(resultat).bodyJson().doesNotHavePath("$.contenu[0].cle");
        assertThat(resultat).bodyJson().extractingPath("$.contenu[0].derniereUtilisationLe").isNull();
    }
    @Test
    void doitIgnorerUnTriInconnuAuLieuDEchouer() throws Exception {
        String jeton = inscrireEtConnecter();

        MvcTestResult resultat = mvc.get().uri("/dashboard/cles?sort=nimportequoi")
                .header(HttpHeaders.AUTHORIZATION, bearer(jeton))
                .exchange();

        assertThat(resultat).hasStatus(HttpStatus.OK);
    }
    @Test
    void doitRevoquerUneCleEnGardantSaLigneEnBase() throws Exception {
        String jeton = inscrireEtConnecter();
        String cleId = JsonPath.read(corps(creerCle(jeton, "Site web", "LIVE")), "$.id");

        MvcTestResult resultat = revoquer(jeton, cleId);

        assertThat(resultat).hasStatus(HttpStatus.NO_CONTENT);
        assertThat(revoqueeLe(cleId)).isNotNull();
        assertThat(revoquer(jeton, cleId)).hasStatus(HttpStatus.NO_CONTENT);
    }

    @Test
    void unCompteNeDoitNiVoirNiRevoquerLesClesDUnAutre() throws Exception {
        String jetonA = inscrireEtConnecter();
        String jetonB = inscrireEtConnecter();
        String cleDeA = JsonPath.read(corps(creerCle(jetonA, "Application de A", "LIVE")), "$.id");

        MvcTestResult revocationParB = revoquer(jetonB, cleDeA);
        MvcTestResult listeDeB = mvc.get().uri("/dashboard/cles").header(HttpHeaders.AUTHORIZATION, bearer(jetonB))
                .exchange();

        assertThat(revocationParB).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(revoqueeLe(cleDeA)).isNull();
        List<String> idsVusParB = JsonPath.read(corps(listeDeB), "$.contenu[*].id");
        assertThat(idsVusParB).doesNotContain(cleDeA);
    }

    private String inscrireEtConnecter() throws Exception {
        String email = "dev-" + UUID.randomUUID() + "@exemple.fr";
        MvcTestResult inscription = mvc.post().uri("/auth/inscription")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"nomProjet": "Projet test", "email": "%s", "motDePasse": "%s"}
                        """.formatted(email, MOT_DE_PASSE))
                .exchange();
        assertThat(inscription).hasStatus(HttpStatus.CREATED);

        MvcTestResult connexion = mvc.post().uri("/auth/connexion")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "%s", "motDePasse": "%s"}
                        """.formatted(email, MOT_DE_PASSE))
                .exchange();
        assertThat(connexion).hasStatus(HttpStatus.OK);
        return JsonPath.read(corps(connexion), "$.jeton");
    }

    private MvcTestResult creerCle(String jeton, String nom, String environnement) {
        return mvc.post().uri("/dashboard/cles")
                .header(HttpHeaders.AUTHORIZATION, bearer(jeton))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"nom": "%s", "environnement": "%s"}
                        """.formatted(nom, environnement))
                .exchange();
    }

    private MvcTestResult revoquer(String jeton, String cleId) {
        return mvc.delete().uri("/dashboard/cles/{id}", cleId)
                .header(HttpHeaders.AUTHORIZATION, bearer(jeton))
                .exchange();
    }

    private Object revoqueeLe(String cleId) {
        return jdbc.sql("SELECT revoquee_le FROM cle_api WHERE id = ?")
                .param(UUID.fromString(cleId))
                .query().singleRow()
                .get("revoquee_le");
    }

    private static String bearer(String jeton) {
        return "Bearer " + jeton;
    }

    private static String corps(MvcTestResult resultat) throws Exception {
        return resultat.getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private static String sha256(String valeur) throws Exception {
        byte[] hash = MessageDigest.getInstance("SHA-256").digest(valeur.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(hash);
    }
}
