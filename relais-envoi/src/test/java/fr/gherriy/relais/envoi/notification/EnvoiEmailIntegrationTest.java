package fr.gherriy.relais.envoi.notification;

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
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.client.RestClient;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.kafka.KafkaContainer;

import com.jayway.jsonpath.JsonPath;

import fr.gherriy.relais.envoi.TestcontainersConfiguration;
import static fr.gherriy.relais.envoi.TestcontainersConfiguration.PORT_API_MAILPIT;
import static fr.gherriy.relais.envoi.notification.EcouteurNotifications.TOPIC_NOTIFICATIONS_DEMANDEES;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class EnvoiEmailIntegrationTest {

    @Autowired
    private KafkaContainer kafka;

    @Autowired
    private GenericContainer<?> mailpitContainer;

    private final RestClient client = RestClient.create();

    @Test
    void doitEnvoyerDansMailpitLEmailDUneNotificationPublieeParRelaisApi() throws Exception {
        UUID id = UUID.randomUUID();
        String sujet = "Bienvenue " + id;

        publier(id.toString(), messageCommeRelaisApi(id, sujet));

        String email = attendreEmail(sujet);
        assertThat((String) JsonPath.read(email, "$.From.Address")).isEqualTo("notifications@relais.local");
        assertThat((String) JsonPath.read(email, "$.To[0].Address")).isEqualTo("client@exemple.fr");
        assertThat((String) JsonPath.read(email, "$.Text")).contains("Merci pour votre inscription.");
    }

    @Test
    void doitIgnorerUnMessageIlisibleEtEnvoyerLesSuivants() throws Exception {
        UUID id = UUID.randomUUID();
        String sujet = "Après un message illisible " + id;

        // Même clé : les deux messages vont dans la même partition, l'un derrière l'autre.
        publier(id.toString(), "{ce n'est pas du JSON");
        publier(id.toString(), messageCommeRelaisApi(id, sujet));

        attendreEmail(sujet);
    }

    /** JSON identique à celui que publie relais-api (voir NotificationIntegrationTest dans relais-api). */
    private static String messageCommeRelaisApi(UUID id, String sujet) {
        return """
                {"notificationId":"%s","compteId":"%s","canal":"EMAIL","destinataire":"client@exemple.fr",\
                "sujet":"%s","contenu":"Merci pour votre inscription.","creeLe":"2026-12-05T21:49:08.513797Z"}"""
                .formatted(id, UUID.randomUUID(), sujet);
    }

    private void publier(String cle, String valeur) throws Exception {
        Map<String, Object> config = Map.of(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers());
        try (KafkaProducer<String, String> producteur =
                new KafkaProducer<>(config, new StringSerializer(), new StringSerializer())) {
            producteur.send(new ProducerRecord<>(TOPIC_NOTIFICATIONS_DEMANDEES, cle, valeur)).get(10, TimeUnit.SECONDS);
        }
    }

    /** Interroge l'API de Mailpit jusqu'à trouver l'email, puis renvoie son détail en JSON. */
    private String attendreEmail(String sujet) throws InterruptedException {
        String mailpit = "http://" + mailpitContainer.getHost() + ":" + mailpitContainer.getMappedPort(PORT_API_MAILPIT);
        Instant limite = Instant.now().plusSeconds(20);
        while (Instant.now().isBefore(limite)) {
            String liste = client.get().uri(mailpit + "/api/v1/messages").retrieve().body(String.class);
            List<String> ids = JsonPath.read(liste, "$.messages[?(@.Subject == '" + sujet + "')].ID");
            if (!ids.isEmpty()) {
                return client.get().uri(mailpit + "/api/v1/message/" + ids.getFirst()).retrieve().body(String.class);
            }
            Thread.sleep(500);
        }
        throw new AssertionError("Aucun email reçu dans Mailpit avec le sujet : " + sujet);
    }
}
