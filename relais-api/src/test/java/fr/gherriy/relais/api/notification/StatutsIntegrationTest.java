package fr.gherriy.relais.api.notification;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringSerializer;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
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
import org.testcontainers.kafka.KafkaContainer;

import com.jayway.jsonpath.JsonPath;

import fr.gherriy.relais.api.TestcontainersConfiguration;
import static fr.gherriy.relais.api.notification.NotificationKafkaConfig.TOPIC_NOTIFICATIONS_STATUTS;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class StatutsIntegrationTest {

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private KafkaContainer kafka;

    @Test
    void doitEnregistrerChaqueTentativePuisPasserLaNotificationEnEnvoyee() throws Exception {
        NotificationCreee notification = creerNotification();
        UUID id = notification.id();

        publierStatut(id, 1, "NOUVEL_ESSAI", "\"MailSendException\"");
        publierStatut(id, 2, "ENVOYE", "null");

        attendreStatut(id, "ENVOYEE");
        assertThat(tentatives(id))
                .extracting(ligne -> ligne.get("numero"), ligne -> ligne.get("statut"), ligne -> ligne.get("message_erreur"))
                .containsExactly(
                        tuple(1, "ECHEC", "MailSendException"),
                        tuple(2, "SUCCES", null));

        MvcTestResult lecture = mvc.get().uri("/v1/notifications/{id}", id)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + notification.cle())
                .exchange();
        assertThat(lecture).hasStatus(HttpStatus.OK);
        assertThat(lecture).bodyJson().extractingPath("$.statut").isEqualTo("ENVOYEE");
    }

    @Test
    void doitRenvoyer404PourLaNotificationDUnAutreCompte() throws Exception {
        NotificationCreee celleDeQuelquUnDAutre = creerNotification();
        NotificationCreee laMienne = creerNotification();

        MvcTestResult lecture = mvc.get().uri("/v1/notifications/{id}", celleDeQuelquUnDAutre.id())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + laMienne.cle())
                .exchange();

        assertThat(lecture).hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void doitPasserLaNotificationEnEchecApresLeDernierEssai() throws Exception {
        UUID id = creerNotification().id();

        publierStatut(id, 1, "NOUVEL_ESSAI", "\"MailSendException\"");
        publierStatut(id, 2, "NOUVEL_ESSAI", "\"MailSendException\"");
        publierStatut(id, 3, "ECHEC", "\"MailSendException\"");

        attendreStatut(id, "ECHEC");
        assertThat(tentatives(id)).hasSize(3);
    }

    @Test
    void doitIgnorerUnStatutRecuDeuxFois() throws Exception {
        UUID id = creerNotification().id();

        publierStatut(id, 1, "NOUVEL_ESSAI", "\"MailSendException\"");
        publierStatut(id, 1, "NOUVEL_ESSAI", "\"MailSendException\""); // doublon
        publierStatut(id, 2, "ENVOYE", "null");

        // Même clé, donc même partition, donc lus dans l'ordre : quand ENVOYEE est visible, le doublon a été traité.
        attendreStatut(id, "ENVOYEE");
        assertThat(tentatives(id)).hasSize(2);
    }

    /** Inscrit un compte, puis crée une notification par l'API, comme le ferait un vrai client. */
    private NotificationCreee creerNotification() throws Exception {
        MvcTestResult inscription = mvc.post().uri("/auth/inscription")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"nomProjet": "Projet test", "email": "dev-%s@exemple.fr", "motDePasse": "motdepasse-solide"}
                        """.formatted(UUID.randomUUID()))
                .exchange();
        assertThat(inscription).hasStatus(HttpStatus.CREATED);
        String cle = JsonPath.read(corps(inscription), "$.cleApi");

        MvcTestResult envoi = mvc.post().uri("/v1/notifications")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + cle)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"canal": "EMAIL", "destinataire": "client@exemple.fr",
                         "sujet": "Bienvenue", "contenu": "Merci pour votre inscription."}
                        """)
                .exchange();
        assertThat(envoi).hasStatus(HttpStatus.ACCEPTED);
        return new NotificationCreee(UUID.fromString(JsonPath.read(corps(envoi), "$.id")), cle);
    }

    /** Publie le JSON exact que produit relais-envoi : c'est le contrat entre les deux services. */
    private void publierStatut(UUID id, int essai, String resultat, String erreurJson) throws Exception {
        String json = """
                {"notificationId":"%s","numeroEssai":%d,"resultat":"%s","erreur":%s,"tenteeLe":"2026-12-07T10:00:00Z"}"""
                .formatted(id, essai, resultat, erreurJson);
        Map<String, Object> config = Map.of(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers());
        try (KafkaProducer<String, String> producteur =
                new KafkaProducer<>(config, new StringSerializer(), new StringSerializer())) {
            producteur.send(new ProducerRecord<>(TOPIC_NOTIFICATIONS_STATUTS, id.toString(), json))
                    .get(10, TimeUnit.SECONDS);
        }
    }

    private void attendreStatut(UUID id, String attendu) throws InterruptedException {
        Instant limite = Instant.now().plusSeconds(15);
        String statut = null;
        while (Instant.now().isBefore(limite)) {
            statut = jdbc.sql("SELECT statut FROM notification WHERE id = ?").param(id).query(String.class).single();
            if (attendu.equals(statut)) {
                return;
            }
            Thread.sleep(200);
        }
        throw new AssertionError("Statut attendu " + attendu + ", obtenu " + statut + " pour la notification " + id);
    }

    private List<Map<String, Object>> tentatives(UUID id) {
        return jdbc.sql("SELECT numero, statut, message_erreur FROM tentative WHERE notification_id = ? ORDER BY numero")
                .param(id)
                .query().listOfRows();
    }

    private static String corps(MvcTestResult resultat) throws Exception {
        return resultat.getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private record NotificationCreee(UUID id, String cle) {
    }
}
