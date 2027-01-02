package fr.gherriy.relais.api.modele;

import java.nio.charset.StandardCharsets;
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
class ModeleIntegrationTest {

    private static final String MOT_DE_PASSE = "motdepasse-solide";
    private static final String RESET = """
            {"nom": "Réinitialiser le mot de passe", "code": "reset-mot-de-passe", "canal": "EMAIL",
             "objet": "{{prenom}}, réinitialisez votre mot de passe",
             "message": "Bonjour {{prenom}},\\nVoici votre lien : {{lien}}"}
            """;

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private JdbcClient jdbc;

    @Test
    void doitEnvoyerUneNotificationAvecLeTexteDuModeleEtLesVariablesRemplacees() throws Exception {
        Compte compte = inscrire();
        assertThat(creer(compte.jeton(), RESET)).hasStatus(HttpStatus.CREATED);

        MvcTestResult resultat = envoyer(compte.cle(), """
                {"canal": "EMAIL", "destinataire": "karim@exemple.fr", "modele": "reset-mot-de-passe",
                 "variables": {"prenom": "Karim", "lien": "https://exemple.fr/r/8k2"}}
                """);

        assertThat(resultat).hasStatus(HttpStatus.ACCEPTED);
        Map<String, Object> ligne = jdbc.sql("SELECT sujet, contenu FROM notification WHERE id = ?")
                .param(UUID.fromString(JsonPath.read(corps(resultat), "$.id")))
                .query().singleRow();
        assertThat(ligne.get("sujet")).isEqualTo("Karim, réinitialisez votre mot de passe");
        assertThat(ligne.get("contenu")).isEqualTo("Bonjour Karim,\nVoici votre lien : https://exemple.fr/r/8k2");
    }

    @Test
    void doitRefuserLEnvoiEtListerLesVariablesManquantes() throws Exception {
        Compte compte = inscrire();
        creer(compte.jeton(), RESET);

        MvcTestResult resultat = envoyer(compte.cle(), """
                {"canal": "EMAIL", "destinataire": "karim@exemple.fr", "modele": "reset-mot-de-passe",
                 "variables": {"prenom": "Karim"}}
                """);

        assertThat(resultat).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(resultat).bodyJson().extractingPath("$.variablesManquantes").asArray().containsExactly("lien");
        assertThat(nombreDeNotifications(compte)).isZero();
    }

    @Test
    void doitRefuserLeModeleDUnAutreCompte() throws Exception {
        Compte proprietaire = inscrire();
        creer(proprietaire.jeton(), RESET);
        Compte autre = inscrire();

        MvcTestResult resultat = envoyer(autre.cle(), """
                {"canal": "EMAIL", "destinataire": "karim@exemple.fr", "modele": "reset-mot-de-passe",
                 "variables": {"prenom": "Karim", "lien": "https://exemple.fr"}}
                """);

        assertThat(resultat).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(resultat).bodyJson().extractingPath("$.title").isEqualTo("Modèle inconnu");
    }

    @Test
    void doitGererLeCycleDeVieDUnModeleSansVoirCeuxDesAutresComptes() throws Exception {
        Compte compte = inscrire();
        Compte autre = inscrire();
        String id = JsonPath.read(corps(creer(compte.jeton(), RESET)), "$.id");

        assertThat(creer(compte.jeton(), RESET)).hasStatus(HttpStatus.CONFLICT);
        assertThat(creer(autre.jeton(), RESET)).hasStatus(HttpStatus.CREATED);

        MvcTestResult modification = mvc.put().uri("/dashboard/modeles/{id}", id)
                .header(HttpHeaders.AUTHORIZATION, bearer(compte.jeton()))
                .contentType(MediaType.APPLICATION_JSON)
                .content(RESET.replace("Bonjour", "Salut"))
                .exchange();
        assertThat(modification).hasStatus(HttpStatus.OK);
        assertThat(modification).bodyJson().extractingPath("$.variables").asArray().containsExactly("prenom", "lien");

        List<String> idsVusParAutre = JsonPath.read(corps(mvc.get().uri("/dashboard/modeles")
                .header(HttpHeaders.AUTHORIZATION, bearer(autre.jeton())).exchange()), "$.contenu[*].id");
        assertThat(idsVusParAutre).hasSize(1).doesNotContain(id);
        assertThat(mvc.delete().uri("/dashboard/modeles/{id}", id)
                .header(HttpHeaders.AUTHORIZATION, bearer(autre.jeton())).exchange()).hasStatus(HttpStatus.NOT_FOUND);

        assertThat(mvc.delete().uri("/dashboard/modeles/{id}", id)
                .header(HttpHeaders.AUTHORIZATION, bearer(compte.jeton())).exchange())
                .hasStatus(HttpStatus.NO_CONTENT);
        assertThat(mvc.get().uri("/dashboard/modeles/{id}", id)
                .header(HttpHeaders.AUTHORIZATION, bearer(compte.jeton())).exchange())
                .hasStatus(HttpStatus.NOT_FOUND);
    }

    private Compte inscrire() throws Exception {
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
        return new Compte(UUID.fromString(JsonPath.read(corps(inscription), "$.compteId")),
                JsonPath.read(corps(inscription), "$.cleApi"), JsonPath.read(corps(connexion), "$.jeton"));
    }

    private MvcTestResult creer(String jeton, String corps) {
        return mvc.post().uri("/dashboard/modeles")
                .header(HttpHeaders.AUTHORIZATION, bearer(jeton))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corps)
                .exchange();
    }

    private MvcTestResult envoyer(String cle, String corps) {
        return mvc.post().uri("/v1/notifications")
                .header(HttpHeaders.AUTHORIZATION, bearer(cle))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corps)
                .exchange();
    }

    private long nombreDeNotifications(Compte compte) {
        return jdbc.sql("SELECT count(*) FROM notification WHERE compte_id = ?").param(compte.id())
                .query(Long.class).single();
    }

    private static String bearer(String jeton) {
        return "Bearer " + jeton;
    }

    private static String corps(MvcTestResult resultat) throws Exception {
        return resultat.getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private record Compte(UUID id, String cle, String jeton) {
    }
}
