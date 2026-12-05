package fr.gherriy.relais.api.securite;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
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
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.jayway.jsonpath.JsonPath;

import fr.gherriy.relais.api.TestcontainersConfiguration;
import fr.gherriy.relais.api.cleapi.CleApiAuthentifiee;
import fr.gherriy.relais.api.cleapi.CleApiRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import({ TestcontainersConfiguration.class, VerificationCleApiIntegrationTest.ControleurDeTest.class })
class VerificationCleApiIntegrationTest {

    private static final String MOT_DE_PASSE = "motdepasse-solide";

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private CleApiRepository cleApiRepository;

    @Autowired
    private TransactionTemplate transaction;

    @Test
    void doitReconnaitreLeCompteEtMettreAJourLaDerniereUtilisation() throws Exception {
        Application application = inscrire();
        assertThat(colonne(application, "derniere_utilisation_le")).isNull();

        MvcTestResult resultat = appeler(application.cle());

        assertThat(resultat).hasStatus(HttpStatus.OK);
        assertThat(resultat).bodyJson().extractingPath("$.compteId").isEqualTo(application.compteId().toString());
        assertThat(resultat).bodyJson().extractingPath("$.cleId").isEqualTo(application.cleId().toString());
        assertThat(colonne(application, "derniere_utilisation_le")).isNotNull();
    }

    @Test
    void doitRefuserUneCleRevoqueeQuiFonctionnaitJusteAvant() throws Exception {
        Application application = inscrire();
        assertThat(appeler(application.cle())).hasStatus(HttpStatus.OK);
        Object derniereUtilisation = colonne(application, "derniere_utilisation_le");

        revoquer(application);

        assertThat(appeler(application.cle())).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(colonne(application, "derniere_utilisation_le")).isEqualTo(derniereUtilisation);
    }

    @Test
    void doitRefuserUneCleInconnue() {
        assertThat(appeler("rl_test_cette-cle-n-existe-pas")).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void neDoitNiMarquerNiReactiverUneCleRevoquee() throws Exception {
        Application application = inscrire();
        revoquer(application);
        Object revoqueeLe = colonne(application, "revoquee_le");

        Integer lignesModifiees = transaction.execute(
                statut -> cleApiRepository.marquerUtilisee(application.cleId(), Instant.now()));

        assertThat(lignesModifiees).isZero();
        assertThat(colonne(application, "revoquee_le")).isNotNull().isEqualTo(revoqueeLe);
        assertThat(colonne(application, "derniere_utilisation_le")).isNull();
    }

    private Application inscrire() throws Exception {
        String email = "dev-" + UUID.randomUUID() + "@exemple.fr";
        MvcTestResult inscription = mvc.post().uri("/auth/inscription")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"nomProjet": "Projet test", "email": "%s", "motDePasse": "%s"}
                        """.formatted(email, MOT_DE_PASSE))
                .exchange();
        assertThat(inscription).hasStatus(HttpStatus.CREATED);

        UUID compteId = UUID.fromString(JsonPath.read(corps(inscription), "$.compteId"));
        UUID cleId = jdbc.sql("SELECT id FROM cle_api WHERE compte_id = ?")
                .param(compteId)
                .query(UUID.class).single();
        return new Application(email, compteId, cleId, JsonPath.read(corps(inscription), "$.cleApi"));
    }

    private void revoquer(Application application) throws Exception {
        MvcTestResult connexion = mvc.post().uri("/auth/connexion")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "%s", "motDePasse": "%s"}
                        """.formatted(application.email(), MOT_DE_PASSE))
                .exchange();
        String jeton = JsonPath.read(corps(connexion), "$.jeton");

        assertThat(mvc.delete().uri("/dashboard/cles/{id}", application.cleId())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + jeton)).hasStatus(HttpStatus.NO_CONTENT);
    }

    private MvcTestResult appeler(String cle) {
        return mvc.get().uri("/v1/test-cle").header(HttpHeaders.AUTHORIZATION, "Bearer " + cle).exchange();
    }

    private Object colonne(Application application, String nom) {
        return jdbc.sql("SELECT derniere_utilisation_le, revoquee_le FROM cle_api WHERE id = ?")
                .param(application.cleId())
                .query().singleRow()
                .get(nom);
    }

    private static String corps(MvcTestResult resultat) throws Exception {
        return resultat.getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private record Application(String email, UUID compteId, UUID cleId, String cle) {
    }

    /** Route réservée aux tests : vérifie le filtre sans dépendre d'une route métier. */
    @RestController
    static class ControleurDeTest {

        @GetMapping("/v1/test-cle")
        CleApiAuthentifiee application(@AuthenticationPrincipal CleApiAuthentifiee application) {
            return application;
        }
    }
}
