package fr.gherriy.relais.envoi.reessai;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.kafka.listener.ListenerExecutionFailedException;
import org.springframework.kafka.support.serializer.DeserializationException;
import org.springframework.mail.MailSendException;

import fr.gherriy.relais.envoi.notification.Canal;
import fr.gherriy.relais.envoi.notification.NotificationDemandee;

@ExtendWith(OutputCaptureExtension.class)
class EchecDefinitifTest {

    private static final String TOPIC = "notifications.demandees";

    private final EchecDefinitif echecDefinitif = new EchecDefinitif();

    @Test
    void doitSignalerLEchecDefinitifAvecLIdEtLeTypeDErreurSansLAdresse(CapturedOutput sortie) {
        UUID id = UUID.randomUUID();
        NotificationDemandee notification = new NotificationDemandee(id, UUID.randomUUID(), Canal.EMAIL,
                "client@exemple.fr", "Bienvenue", "Merci pour votre inscription.", Instant.now());
        ConsumerRecord<String, NotificationDemandee> message = new ConsumerRecord<>(TOPIC, 0, 42L, id.toString(), notification);
        Exception erreur = new ListenerExecutionFailedException("Échec du listener",
                new MailSendException("550 <client@exemple.fr> destinataire inconnu"));

        echecDefinitif.accept(message, erreur);

        assertThat(sortie).contains("Échec définitif de l'envoi")
                .contains(id.toString())
                .contains("MailSendException")
                .doesNotContain("client@exemple.fr");
    }

    @Test
    void doitSignalerUnMessageIllisibleSansLeConfondreAvecUnEchecDEnvoi(CapturedOutput sortie) {
        byte[] contenu = "{ce n'est pas du JSON".getBytes(StandardCharsets.UTF_8);
        ConsumerRecord<String, Object> message = new ConsumerRecord<>(TOPIC, 1, 7L, "cle", null);
        Exception erreur = new ListenerExecutionFailedException("Échec du listener",
                new DeserializationException("JSON invalide", contenu, false, new IllegalStateException("analyse")));

        echecDefinitif.accept(message, erreur);

        assertThat(sortie).contains("Message illisible ignoré : partition=1, offset=7")
                .doesNotContain("Échec définitif");
    }
}
