package fr.gherriy.relais.api.notification;

import static fr.gherriy.relais.api.notification.NotificationKafkaConfig.TOPIC_NOTIFICATIONS_DEMANDEES;
import static fr.gherriy.relais.api.notification.NotificationKafkaConfig.TOPIC_NOTIFICATIONS_STATUTS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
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

/** Parcours complet d'une relance : échec définitif, relance depuis le tableau de bord, nouvelle tentative 4. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class RelanceIntegrationTest {

    private static final String MOT_DE_PASSE = "motdepasse-solide";

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private KafkaContainer kafka;

    @Test
    void doitRepublierUnEnvoiEnEchecPuisEnregistrerLaTentative4() throws Exception {
        Compte compte = inscrireEtConnecter();
        UUID id = envoyer(compte.cle());
        echouerTroisFois(id);

        MvcTestResult relance = relancer(compte.jeton(), id);

        assertThat(relance).hasStatus(HttpStatus.ACCEPTED);
        assertThat(relance).bodyJson().extractingPath("$.statut").isEqualTo("EN_ATTENTE");
        assertThat(statut(id)).isEqualTo("EN_ATTENTE");
        String message = lireMessageDeRelance(id);
        assertThat((String) JsonPath.read(message, "$.destinataire")).isEqualTo("client@exemple.fr");

        publierStatut(id, 4, "ENVOYE", "null");

        attendreStatut(id, "ENVOYEE");
        assertThat(tentatives(id))
                .extracting(ligne -> ligne.get("numero"), ligne -> ligne.get("statut"))
                .containsExactly(
                        tuple(1, "ECHEC"), tuple(2, "ECHEC"), tuple(3, "ECHEC"), tuple(4, "SUCCES"));
    }

    @Test
    void doitRefuserDeRelancerUnEnvoiQuiNEstPasEnEchec() throws Exception {
        Compte compte = inscrireEtConnecter();
        UUID id = envoyer(compte.cle());

        MvcTestResult relance = relancer(compte.jeton(), id);

        assertThat(relance).hasStatus(HttpStatus.CONFLICT);
        assertThat(statut(id)).isEqualTo("EN_ATTENTE");
    }

    @Test
    void doitRenvoyer404PourLEnvoiDUnAutreCompteSansLeModifier() throws Exception {
        Compte proprietaire = inscrireEtConnecter();
        UUID id = envoyer(proprietaire.cle());
        echouerTroisFois(id);
        Compte autre = inscrireEtConnecter();

        MvcTestResult relance = relancer(autre.jeton(), id);

        assertThat(relance).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(statut(id)).isEqualTo("ECHEC");
    }

    private Compte inscrireEtConnecter() throws Exception {
        String email = "dev-%s@exemple.fr".formatted(UUID.randomUUID());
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
        return new Compte(JsonPath.read(corps(inscription), "$.cleApi"), JsonPath.read(corps(connexion), "$.jeton"));
    }

    private UUID envoyer(String cle) throws Exception {
        MvcTestResult envoi = mvc.post().uri("/v1/notifications")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + cle)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"canal": "EMAIL", "destinataire": "client@exemple.fr",
                         "sujet": "Bienvenue", "contenu": "Merci pour votre inscription."}
                        """)
                .exchange();
        assertThat(envoi).hasStatus(HttpStatus.ACCEPTED);
        return UUID.fromString(JsonPath.read(corps(envoi), "$.id"));
    }

    /** Joue les trois essais ratés tels que relais-envoi les publie. */
    private void echouerTroisFois(UUID id) throws Exception {
        publierStatut(id, 1, "NOUVEL_ESSAI", "\"MailSendException\"");
        publierStatut(id, 2, "NOUVEL_ESSAI", "\"MailSendException\"");
        publierStatut(id, 3, "ECHEC", "\"MailSendException\"");
        attendreStatut(id, "ECHEC");
    }

    private MvcTestResult relancer(String jeton, UUID id) {
        return mvc.post().uri("/dashboard/notifications/{id}/relance", id)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + jeton)
                .exchange();
    }

    private void publierStatut(UUID id, int essai, String resultat, String erreurJson) throws Exception {
        String json = """
                {"notificationId":"%s","numeroEssai":%d,"resultat":"%s","erreur":%s,"tenteeLe":"2026-12-29T10:00:00Z"}"""
                .formatted(id, essai, resultat, erreurJson);
        Map<String, Object> config = Map.of(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers());
        try (KafkaProducer<String, String> producteur =
                new KafkaProducer<>(config, new StringSerializer(), new StringSerializer())) {
            producteur.send(new ProducerRecord<>(TOPIC_NOTIFICATIONS_STATUTS, id.toString(), json))
                    .get(10, TimeUnit.SECONDS);
        }
    }

    /** Le topic contient aussi le premier envoi (premierEssai 1) : on attend celui de la relance. */
    private String lireMessageDeRelance(UUID id) {
        Map<String, Object> config = Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers(),
                ConsumerConfig.GROUP_ID_CONFIG, "test-" + UUID.randomUUID(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        try (KafkaConsumer<String, String> consommateur =
                new KafkaConsumer<>(config, new StringDeserializer(), new StringDeserializer())) {
            consommateur.subscribe(List.of(TOPIC_NOTIFICATIONS_DEMANDEES));
            Instant limite = Instant.now().plusSeconds(15);
            while (Instant.now().isBefore(limite)) {
                for (ConsumerRecord<String, String> message : consommateur.poll(Duration.ofMillis(500))) {
                    if (id.toString().equals(message.key())
                            && (Integer) JsonPath.read(message.value(), "$.premierEssai") == 4) {
                        return message.value();
                    }
                }
            }
        }
        throw new AssertionError("Aucun message de relance (premierEssai 4) pour la notification " + id);
    }

    private String statut(UUID id) {
        return jdbc.sql("SELECT statut FROM notification WHERE id = ?").param(id).query(String.class).single();
    }

    private void attendreStatut(UUID id, String attendu) throws InterruptedException {
        Instant limite = Instant.now().plusSeconds(15);
        String statut = null;
        while (Instant.now().isBefore(limite)) {
            statut = statut(id);
            if (attendu.equals(statut)) {
                return;
            }
            Thread.sleep(200);
        }
        throw new AssertionError("Statut attendu " + attendu + ", obtenu " + statut + " pour la notification " + id);
    }

    private List<Map<String, Object>> tentatives(UUID id) {
        return jdbc.sql("SELECT numero, statut FROM tentative WHERE notification_id = ? ORDER BY numero")
                .param(id)
                .query().listOfRows();
    }

    private static String corps(MvcTestResult resultat) throws Exception {
        return resultat.getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private record Compte(String cle, String jeton) {
    }
}
