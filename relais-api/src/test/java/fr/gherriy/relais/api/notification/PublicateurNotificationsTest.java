package fr.gherriy.relais.api.notification;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import org.apache.kafka.common.errors.TimeoutException;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.kafka.core.KafkaTemplate;

@ExtendWith({ MockitoExtension.class, OutputCaptureExtension.class })
class PublicateurNotificationsTest {

    private static final String TOPIC = "notifications.demandees";

    @Mock
    private KafkaTemplate<String, NotificationDemandee> kafkaTemplate;

    @InjectMocks
    private PublicateurNotifications publicateur;

    private final NotificationDemandee message = new NotificationDemandee(UUID.randomUUID(), UUID.randomUUID(),
            Canal.EMAIL, "client@exemple.fr", "Bienvenue", "Merci pour votre inscription.", Instant.now(), 1);

    @Test
    void doitPublierSurLeTopicAvecLIdDeLaNotificationCommeCle() {
        when(kafkaTemplate.send(eq(TOPIC), anyString(), any(NotificationDemandee.class)))
                .thenReturn(new CompletableFuture<>());

        publicateur.publier(message);

        verify(kafkaTemplate).send(TOPIC, message.notificationId().toString(), message);
    }

    @Test
    void neDoitPasFaireEchouerLaRequeteQuandKafkaRefuseLeMessage(CapturedOutput sortie) {
        when(kafkaTemplate.send(eq(TOPIC), anyString(), any(NotificationDemandee.class)))
                .thenReturn(CompletableFuture.failedFuture(new TimeoutException("Kafka indisponible")));

        assertThatCode(() -> publicateur.publier(message)).doesNotThrowAnyException();

        assertThat(sortie).contains("Échec de publication dans Kafka")
                .contains(message.notificationId().toString())
                .doesNotContain("client@exemple.fr")
                .doesNotContain("Merci pour votre inscription.");
    }

    @Test
    void neDoitPasFaireEchouerLaRequeteQuandLEnvoiEchoueImmediatement(CapturedOutput sortie) {
        when(kafkaTemplate.send(eq(TOPIC), anyString(), any(NotificationDemandee.class)))
                .thenThrow(new TimeoutException("Métadonnées Kafka introuvables"));

        assertThatCode(() -> publicateur.publier(message)).doesNotThrowAnyException();

        assertThat(sortie).contains("Échec de publication dans Kafka")
                .contains(message.notificationId().toString());
    }
}
