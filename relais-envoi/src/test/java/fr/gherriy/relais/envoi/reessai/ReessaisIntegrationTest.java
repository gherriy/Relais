package fr.gherriy.relais.envoi.reessai;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;

import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringSerializer;
import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Import;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.testcontainers.kafka.KafkaContainer;

import fr.gherriy.relais.envoi.TestcontainersConfiguration;
import static fr.gherriy.relais.envoi.notification.EcouteurNotifications.TOPIC_NOTIFICATIONS_DEMANDEES;

@SpringBootTest(properties = "relais.envoi.reessais.delai-initial=600ms")
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
@ExtendWith(OutputCaptureExtension.class)
class ReessaisIntegrationTest {

    @Autowired
    private KafkaContainer kafka;

    @MockitoSpyBean
    private JavaMailSender mailSender;

    @Test
    void doitFaireTroisEssaisAvecUnDelaiCroissantPuisSignalerLEchecDefinitif(CapturedOutput sortie) throws Exception {
        List<Instant> essais = new CopyOnWriteArrayList<>();
        doAnswer(appel -> {
            essais.add(Instant.now());
            throw new MailSendException("550 <client@exemple.fr> destinataire refusé");
        }).when(mailSender).send(any(SimpleMailMessage.class));
        UUID id = UUID.randomUUID();

        publier(id);

        verify(mailSender, timeout(15_000).times(3)).send(any(SimpleMailMessage.class));
        attendreLog(sortie, "Échec définitif de l'envoi, la notification ne sera plus réessayée : notificationId=" + id);

        Duration premierDelai = Duration.between(essais.get(0), essais.get(1));
        Duration deuxiemeDelai = Duration.between(essais.get(1), essais.get(2));
        assertThat(premierDelai).isGreaterThanOrEqualTo(Duration.ofMillis(600));
        assertThat(deuxiemeDelai).isGreaterThanOrEqualTo(Duration.ofMillis(1200))
                .isGreaterThan(premierDelai);
        assertThat(sortie).contains("Essai 1 échoué : notificationId=" + id + ", erreur=MailSendException")
                .contains("Essai 2 échoué : notificationId=" + id)
                .contains("Essai 3 échoué : notificationId=" + id)
                .doesNotContain("client@exemple.fr")
                .doesNotContain("Merci pour votre inscription.");
    }

    @Test
    void doitEnvoyerLEmailQuandUnReessaiReussit(CapturedOutput sortie) throws Exception {
        doAnswer(appel -> {
            throw new MailSendException("SMTP indisponible");
        }).doAnswer(appel -> {
            throw new MailSendException("SMTP indisponible");
        }).doCallRealMethod().when(mailSender).send(any(SimpleMailMessage.class));
        UUID id = UUID.randomUUID();

        publier(id);

        attendreLog(sortie, "Email envoyé : notificationId=" + id);
        assertThat(sortie).contains("Essai 2 échoué : notificationId=" + id)
                .doesNotContain("Échec définitif de l'envoi, la notification ne sera plus réessayée : notificationId=" + id);
    }

    private void publier(UUID id) throws Exception {
        String json = """
                {"notificationId":"%s","compteId":"%s","canal":"EMAIL","destinataire":"client@exemple.fr",\
                "sujet":"Bienvenue","contenu":"Merci pour votre inscription.","creeLe":"2026-12-05T21:49:08.513797Z"}"""
                .formatted(id, UUID.randomUUID());
        Map<String, Object> config = Map.of(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers());
        try (KafkaProducer<String, String> producteur =
                new KafkaProducer<>(config, new StringSerializer(), new StringSerializer())) {
            producteur.send(new ProducerRecord<>(TOPIC_NOTIFICATIONS_DEMANDEES, id.toString(), json)).get(10, TimeUnit.SECONDS);
        }
    }

    private static void attendreLog(CapturedOutput sortie, String texte) throws InterruptedException {
        Instant limite = Instant.now().plusSeconds(20);
        while (Instant.now().isBefore(limite)) {
            if (sortie.getOut().contains(texte)) {
                return;
            }
            Thread.sleep(200);
        }
        throw new AssertionError("Log attendu introuvable : " + texte);
    }
}
