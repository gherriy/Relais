package fr.gherriy.relais.e2e;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

import com.jayway.jsonpath.JsonPath;

/**
 * Parcours complet d'une notification, comme pour un vrai client : appel de POST /v1/notifications, message dans
 * Kafka, envoi de l'email par relais-envoi dans Mailpit, puis statut renvoyé à relais-api par Kafka.
 */
class ParcoursNotificationIntegrationTest {

    private static final String MOT_DE_PASSE = "mot-de-passe-de-test";
    private static final String DESTINATAIRE = "client@exemple.fr";

    private final RestClient client = RestClient.create();

    @AfterEach
    void remettreLeSmtpEnEtatDeMarche() {
        configurerPannesSmtp(0);
    }

    @Test
    void doitEnvoyerLEmailPuisPasserLaNotificationEnEnvoyee() {
        Compte compte = inscrire();
        String sujet = "Bienvenue " + UUID.randomUUID();

        String id = envoyer(compte, sujet);

        String email = attendreEmail(sujet);
        assertThat((String) JsonPath.read(email, "$.To[0].Address")).isEqualTo(DESTINATAIRE);
        assertThat((String) JsonPath.read(email, "$.Text")).contains("Merci pour votre inscription.");

        attendreStatut(compte, id, "ENVOYEE", Duration.ofSeconds(30));
        String detail = detailDansLeTableauDeBord(compte, id);
        assertThat(JsonPath.<List<Integer>>read(detail, "$.tentatives[*].numero")).containsExactly(1);
        assertThat(JsonPath.<List<String>>read(detail, "$.tentatives[*].statut")).containsExactly("SUCCES");
    }

    @Test
    void doitPasserLaNotificationEnEchecApresTroisTentatives() {
        Compte compte = inscrire();
        String sujet = "Serveur SMTP en panne " + UUID.randomUUID();
        configurerPannesSmtp(100);

        String id = envoyer(compte, sujet);

        // Trois essais espacés de 2 s puis 4 s (configuration par défaut de relais-envoi).
        attendreStatut(compte, id, "ECHEC", Duration.ofSeconds(60));
        String detail = detailDansLeTableauDeBord(compte, id);
        assertThat(JsonPath.<List<Integer>>read(detail, "$.tentatives[*].numero")).containsExactly(1, 2, 3);
        assertThat(JsonPath.<List<String>>read(detail, "$.tentatives[*].statut"))
                .containsExactly("ECHEC", "ECHEC", "ECHEC");
        assertThat(emailsAvecLeSujet(sujet)).isEmpty();
    }

    @Test
    void doitEnvoyerLEmailQuandOnRelanceUnEnvoiEnEchec() {
        Compte compte = inscrire();
        String sujet = "Relance après panne " + UUID.randomUUID();
        configurerPannesSmtp(100);
        String id = envoyer(compte, sujet);
        attendreStatut(compte, id, "ECHEC", Duration.ofSeconds(60));
        configurerPannesSmtp(0);

        client.post()
                .uri(EnvironnementRelais.urlRelaisApi() + "/dashboard/notifications/" + id + "/relance")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + connecter(compte))
                .retrieve()
                .toBodilessEntity();

        attendreEmail(sujet);
        attendreStatut(compte, id, "ENVOYEE", Duration.ofSeconds(30));
        String detail = detailDansLeTableauDeBord(compte, id);
        assertThat(JsonPath.<List<Integer>>read(detail, "$.tentatives[*].numero")).containsExactly(1, 2, 3, 4);
        assertThat(JsonPath.<List<String>>read(detail, "$.tentatives[*].statut"))
                .containsExactly("ECHEC", "ECHEC", "ECHEC", "SUCCES");
    }

    /** Un compte neuf par test : chaque test ne voit que ses propres notifications. */
    private Compte inscrire() {
        String email = "e2e-" + UUID.randomUUID() + "@exemple.fr";
        String reponse = client.post()
                .uri(EnvironnementRelais.urlRelaisApi() + "/auth/inscription")
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {"nomProjet":"Parcours de bout en bout","email":"%s","motDePasse":"%s"}"""
                        .formatted(email, MOT_DE_PASSE))
                .retrieve()
                .body(String.class);
        return new Compte(email, JsonPath.read(reponse, "$.cleApi"));
    }

    private String envoyer(Compte compte, String sujet) {
        String reponse = client.post()
                .uri(EnvironnementRelais.urlRelaisApi() + "/v1/notifications")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + compte.cleApi())
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {"canal":"EMAIL","destinataire":"%s","sujet":"%s","contenu":"Merci pour votre inscription."}"""
                        .formatted(DESTINATAIRE, sujet))
                .retrieve()
                .body(String.class);
        return JsonPath.read(reponse, "$.id");
    }

    /** Interroge GET /v1/notifications/{id}, comme le ferait l'application cliente, jusqu'au statut attendu. */
    private void attendreStatut(Compte compte, String id, String statutAttendu, Duration delaiMaximum) {
        Instant limite = Instant.now().plus(delaiMaximum);
        String statut = null;
        while (Instant.now().isBefore(limite)) {
            String reponse = client.get()
                    .uri(EnvironnementRelais.urlRelaisApi() + "/v1/notifications/" + id)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + compte.cleApi())
                    .retrieve()
                    .body(String.class);
            statut = JsonPath.read(reponse, "$.statut");
            if (statutAttendu.equals(statut)) {
                return;
            }
            pause();
        }
        throw new AssertionError("Statut attendu " + statutAttendu + ", dernier statut lu : " + statut);
    }

    /** Détail de l'envoi avec ses tentatives, lu dans le tableau de bord après connexion (JWT). */
    private String detailDansLeTableauDeBord(Compte compte, String id) {
        return client.get()
                .uri(EnvironnementRelais.urlRelaisApi() + "/dashboard/notifications/" + id)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + connecter(compte))
                .retrieve()
                .body(String.class);
    }

    /** Connexion au tableau de bord : renvoie le JWT. */
    private String connecter(Compte compte) {
        String connexion = client.post()
                .uri(EnvironnementRelais.urlRelaisApi() + "/auth/connexion")
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {"email":"%s","motDePasse":"%s"}""".formatted(compte.email(), MOT_DE_PASSE))
                .retrieve()
                .body(String.class);
        return JsonPath.read(connexion, "$.jeton");
    }

    /** Attend l'email dans Mailpit, puis renvoie son détail en JSON. */
    private String attendreEmail(String sujet) {
        Instant limite = Instant.now().plusSeconds(30);
        while (Instant.now().isBefore(limite)) {
            List<String> ids = emailsAvecLeSujet(sujet);
            if (!ids.isEmpty()) {
                return client.get()
                        .uri(EnvironnementRelais.urlMailpit() + "/api/v1/message/" + ids.getFirst())
                        .retrieve()
                        .body(String.class);
            }
            pause();
        }
        throw new AssertionError("Aucun email reçu dans Mailpit avec le sujet : " + sujet);
    }

    private List<String> emailsAvecLeSujet(String sujet) {
        String liste = client.get()
                .uri(EnvironnementRelais.urlMailpit() + "/api/v1/messages")
                .retrieve()
                .body(String.class);
        return JsonPath.read(liste, "$.messages[?(@.Subject == '" + sujet + "')].ID");
    }

    /**
     * Mode « chaos » de Mailpit : avec une probabilité de 100 %, chaque destinataire est refusé par le serveur SMTP
     * (code 451, erreur temporaire), donc chaque essai de relais-envoi échoue. Avec 0 %, tout redevient normal.
     */
    private void configurerPannesSmtp(int probabilite) {
        client.put()
                .uri(EnvironnementRelais.urlMailpit() + "/api/v1/chaos")
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {"Recipient":{"ErrorCode":451,"Probability":%d}}""".formatted(probabilite))
                .retrieve()
                .toBodilessEntity();
    }

    private static void pause() {
        try {
            Thread.sleep(500);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new AssertionError("Attente interrompue", exception);
        }
    }

    private record Compte(String email, String cleApi) {
    }
}
