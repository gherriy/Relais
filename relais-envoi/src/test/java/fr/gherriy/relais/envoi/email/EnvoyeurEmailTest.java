package fr.gherriy.relais.envoi.email;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.Mock;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import fr.gherriy.relais.envoi.notification.Canal;
import fr.gherriy.relais.envoi.notification.NotificationDemandee;

@ExtendWith(MockitoExtension.class)
class EnvoyeurEmailTest {

    @Mock
    private JavaMailSender mailSender;

    private final NotificationDemandee notification = new NotificationDemandee(UUID.randomUUID(), UUID.randomUUID(),
            Canal.EMAIL, "client@exemple.fr", "Bienvenue", "Merci pour votre inscription.", Instant.now(), 1);

    @Test
    void doitEnvoyerLEmailAvecLExpediteurConfigureEtLeContenuDeLaNotification() {
        EnvoyeurEmail envoyeur = new EnvoyeurEmail(mailSender, "notifications@relais.local");

        envoyeur.envoyer(notification);

        ArgumentCaptor<SimpleMailMessage> capte = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(capte.capture());
        SimpleMailMessage email = capte.getValue();
        assertThat(email.getFrom()).isEqualTo("notifications@relais.local");
        assertThat(email.getTo()).containsExactly("client@exemple.fr");
        assertThat(email.getSubject()).isEqualTo("Bienvenue");
        assertThat(email.getText()).isEqualTo("Merci pour votre inscription.");
    }

    @Test
    void doitLaisserRemonterUnEchecSmtp() {
        EnvoyeurEmail envoyeur = new EnvoyeurEmail(mailSender, "notifications@relais.local");
        doThrow(new MailSendException("SMTP indisponible")).when(mailSender).send(any(SimpleMailMessage.class));

        assertThatThrownBy(() -> envoyeur.envoyer(notification)).isInstanceOf(MailSendException.class);
    }
}
