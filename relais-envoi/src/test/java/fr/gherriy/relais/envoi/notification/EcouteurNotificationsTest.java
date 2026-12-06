package fr.gherriy.relais.envoi.notification;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;

import fr.gherriy.relais.envoi.email.EnvoyeurEmail;

@ExtendWith(MockitoExtension.class)
class EcouteurNotificationsTest {

    @Mock
    private EnvoyeurEmail envoyeurEmail;

    @InjectMocks
    private EcouteurNotifications ecouteur;

    private final NotificationDemandee notification = new NotificationDemandee(UUID.randomUUID(), UUID.randomUUID(),
            Canal.EMAIL, "client@exemple.fr", "Bienvenue", "Merci pour votre inscription.", Instant.now());

    @Test
    void doitEnvoyerLEmailDeChaqueNotificationRecue() {
        ecouteur.recevoir(notification);

        verify(envoyeurEmail).envoyer(notification);
    }

    @Test
    void doitLaisserRemonterUnEchecDEnvoiPourQueLOffsetNeSoitPasValide() {
        doThrow(new MailSendException("SMTP indisponible")).when(envoyeurEmail).envoyer(notification);

        assertThatThrownBy(() -> ecouteur.recevoir(notification)).isInstanceOf(MailSendException.class);
    }
}
