package fr.gherriy.relais.envoi.statut;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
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
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.testcontainers.kafka.KafkaContainer;

import fr.gherriy.relais.envoi.TestcontainersConfiguration;
import tools.jackson.databind.json.JsonMapper;

import static fr.gherriy.relais.envoi.notification.EcouteurNotifications.TOPIC_NOTIFICATIONS_DEMANDEES;
import static fr.gherriy.relais.envoi.statut.StatutKafkaConfig.TOPIC_NOTIFICATIONS_STATUTS;

@SpringBootTest(properties = "relais.envoi.reessais.delai-initial=600ms")
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class StatutsIntegrationTest {

    @Autowired
    private KafkaContainer kafka;

    @Autowired
    private JsonMapper jsonMapper;

    @MockitoSpyBean
    private JavaMailSender mailSender;

    @Test
    void doitPublierEnvoyeQuandLEmailPartAuPremierEssai() throws Exception {
        UUID id = UUID.randomUUID();

        publierDemande(id);

        List<ConsumerRecord<String, String>> messages = lireStatuts(id, 1);
        assertThat(messages).hasSize(1);
        // Contrat JSON pur : pas de nom de classe Java dans les en-têtes, relais-api a son propre record.
        assertThat(messages.getFirst().headers().lastHeader("__TypeId__")).isNull();

        ResultatTentative statut = jsonMapper.readValue(messages.getFirst().value(), ResultatTentative.class);
        assertThat(statut.notificationId()).isEqualTo(id);
        assertThat(statut.numeroEssai()).isEqualTo(1);
        assertThat(statut.resultat()).isEqualTo(Resultat.ENVOYE);
        assertThat(statut.erreur()).isNull();
        assertThat(statut.tenteeLe()).isNotNull();
    }

    @Test
    void doitPublierDeuxNouveauxEssaisPuisEchecQuandLesTroisEssaisEchouent() throws Exception {
        doThrow(new MailSendException("SMTP indisponible")).when(mailSender).send(any(SimpleMailMessage.class));
        UUID id = UUID.randomUUID();

        publierDemande(id);

        List<ResultatTentative> statuts = lireStatuts(id, 3).stream()
                .map(message -> jsonMapper.readValue(message.value(), ResultatTentative.class))
                .toList();
        assertThat(statuts)
                .extracting(ResultatTentative::numeroEssai, ResultatTentative::resultat, ResultatTentative::erreur)
                .containsExactly(
                        tuple(1, Resultat.NOUVEL_ESSAI, "MailSendException"),
                        tuple(2, Resultat.NOUVEL_ESSAI, "MailSendException"),
                        tuple(3, Resultat.ECHEC, "MailSendException"));
    }

    private void publierDemande(UUID id) throws Exception {
        String json = """
                {"notificationId":"%s","compteId":"%s","canal":"EMAIL","destinataire":"client@exemple.fr",\
                "sujet":"Bienvenue","contenu":"Merci pour votre inscription.","creeLe":"2026-12-05T21:49:08.513797Z"}"""
                .formatted(id, UUID.randomUUID());
        Map<String, Object> config = Map.of(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers());
        try (KafkaProducer<String, String> producteur =
                new KafkaProducer<>(config, new StringSerializer(), new StringSerializer())) {
            producteur.send(new ProducerRecord<>(TOPIC_NOTIFICATIONS_DEMANDEES, id.toString(), json))
                    .get(10, TimeUnit.SECONDS);
        }
    }

    /** Lit notifications.statuts comme le fera relais-api, et garde les messages de cette notification. */
    private List<ConsumerRecord<String, String>> lireStatuts(UUID id, int attendus) {
        Map<String, Object> config = Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers(),
                ConsumerConfig.GROUP_ID_CONFIG, "test-statuts-" + UUID.randomUUID(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        List<ConsumerRecord<String, String>> recus = new ArrayList<>();
        try (KafkaConsumer<String, String> consommateur =
                new KafkaConsumer<>(config, new StringDeserializer(), new StringDeserializer())) {
            consommateur.subscribe(List.of(TOPIC_NOTIFICATIONS_STATUTS));
            Instant limite = Instant.now().plusSeconds(20);
            while (recus.size() < attendus && Instant.now().isBefore(limite)) {
                for (ConsumerRecord<String, String> message : consommateur.poll(Duration.ofMillis(500))) {
                    if (id.toString().equals(message.key())) {
                        recus.add(message);
                    }
                }
            }
        }
        return recus;
    }
}
