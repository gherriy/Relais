package fr.gherriy.relais.api.notification;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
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
import org.testcontainers.kafka.KafkaContainer;

import com.jayway.jsonpath.JsonPath;

import fr.gherriy.relais.api.TestcontainersConfiguration;
import static fr.gherriy.relais.api.notification.NotificationKafkaConfig.TOPIC_NOTIFICATIONS_DEMANDEES;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class NotificationIntegrationTest {

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private KafkaContainer kafka;

    @Test
    void doitEnregistrerLaNotificationEnAttentePuisLaPublierDansKafka() throws Exception {
        Application application = inscrire();

        MvcTestResult resultat = envoyer(application.cle(), """
                {"canal": "EMAIL", "destinataire": "client@exemple.fr",
                 "sujet": "Bienvenue", "contenu": "Merci pour votre inscription."}
                """);

        assertThat(resultat).hasStatus(HttpStatus.ACCEPTED);
        assertThat(resultat).bodyJson().extractingPath("$.statut").isEqualTo("EN_ATTENTE");
        UUID id = UUID.fromString(JsonPath.read(corps(resultat), "$.id"));

        Map<String, Object> ligne = jdbc.sql("SELECT compte_id, statut, destinataire FROM notification WHERE id = ?")
                .param(id)
                .query().singleRow();
        assertThat(ligne.get("compte_id")).isEqualTo(application.compteId());
        assertThat(ligne.get("statut")).isEqualTo("EN_ATTENTE");
        assertThat(ligne.get("destinataire")).isEqualTo("client@exemple.fr");

        ConsumerRecord<String, String> message = lireMessage(id.toString());
        assertThat(message.headers().lastHeader("__TypeId__")).isNull();
        assertThat((String) JsonPath.read(message.value(), "$.notificationId")).isEqualTo(id.toString());
        assertThat((String) JsonPath.read(message.value(), "$.compteId")).isEqualTo(application.compteId().toString());
        assertThat((String) JsonPath.read(message.value(), "$.canal")).isEqualTo("EMAIL");
        assertThat((String) JsonPath.read(message.value(), "$.destinataire")).isEqualTo("client@exemple.fr");
        assertThat((String) JsonPath.read(message.value(), "$.sujet")).isEqualTo("Bienvenue");
        assertThat((String) JsonPath.read(message.value(), "$.contenu")).isEqualTo("Merci pour votre inscription.");
    }

    @Test
    void neDoitRienEnregistrerQuandLaDemandeEstInvalide() throws Exception {
        Application application = inscrire();

        MvcTestResult resultat = envoyer(application.cle(), """
                {"canal": "EMAIL", "destinataire": "pas-un-email", "sujet": "Bienvenue", "contenu": "Merci."}
                """);

        assertThat(resultat).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(jdbc.sql("SELECT COUNT(*) FROM notification WHERE compte_id = ?")
                .param(application.compteId())
                .query(Long.class).single()).isZero();
    }

    private Application inscrire() throws Exception {
        MvcTestResult inscription = mvc.post().uri("/auth/inscription")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"nomProjet": "Projet test", "email": "dev-%s@exemple.fr", "motDePasse": "motdepasse-solide"}
                        """.formatted(UUID.randomUUID()))
                .exchange();
        assertThat(inscription).hasStatus(HttpStatus.CREATED);
        return new Application(UUID.fromString(JsonPath.read(corps(inscription), "$.compteId")),
                JsonPath.read(corps(inscription), "$.cleApi"));
    }

    private MvcTestResult envoyer(String cle, String corps) {
        return mvc.post().uri("/v1/notifications")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + cle)
                .contentType(MediaType.APPLICATION_JSON)
                .content(corps)
                .exchange();
    }

    /** Lit le topic depuis le début et renvoie le message dont la clé est l'id de la notification. */
    private ConsumerRecord<String, String> lireMessage(String cle) {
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
                    if (cle.equals(message.key())) {
                        return message;
                    }
                }
            }
        }
        throw new AssertionError("Aucun message Kafka reçu pour la notification " + cle);
    }

    private static String corps(MvcTestResult resultat) throws Exception {
        return resultat.getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private record Application(UUID compteId, String cle) {
    }
}
