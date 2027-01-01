package fr.gherriy.relais.envoi.notification;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;

import fr.gherriy.relais.envoi.email.EnvoyeurEmail;
import fr.gherriy.relais.envoi.statut.PublicateurStatuts;
import fr.gherriy.relais.envoi.statut.Resultat;
import fr.gherriy.relais.envoi.statut.ResultatTentative;

@ExtendWith(MockitoExtension.class)
class EcouteurNotificationsTest {

    @Mock
    private EnvoyeurEmail envoyeurEmail;

    @Mock
    private PublicateurStatuts publicateurStatuts;

    @InjectMocks
    private EcouteurNotifications ecouteur;

    private final NotificationDemandee notification = new NotificationDemandee(UUID.randomUUID(), UUID.randomUUID(),
            Canal.EMAIL, "client@exemple.fr", "Bienvenue", "Merci pour votre inscription.", Instant.now(), 1);

    @Test
    void doitEnvoyerLEmailPuisPublierLeStatutEnvoyeAvecLeNumeroDEssai() {
        ecouteur.recevoir(notification, 2);

        verify(envoyeurEmail).envoyer(notification);
        ArgumentCaptor<ResultatTentative> publie = ArgumentCaptor.forClass(ResultatTentative.class);
        verify(publicateurStatuts).publier(publie.capture());
        assertThat(publie.getValue().notificationId()).isEqualTo(notification.notificationId());
        assertThat(publie.getValue().numeroEssai()).isEqualTo(2);
        assertThat(publie.getValue().resultat()).isEqualTo(Resultat.ENVOYE);
        assertThat(publie.getValue().erreur()).isNull();
    }

    @Test
    void doitLaisserRemonterUnEchecDEnvoiSansPublierEnvoye() {
        doThrow(new MailSendException("SMTP indisponible")).when(envoyeurEmail).envoyer(notification);
        assertThatThrownBy(() -> ecouteur.recevoir(notification, 1)).isInstanceOf(MailSendException.class);
        verifyNoInteractions(publicateurStatuts);
    }

    @Test
    void doitContinuerLaNumerotationPourUneRelance() {
        NotificationDemandee relance = new NotificationDemandee(UUID.randomUUID(), UUID.randomUUID(), Canal.EMAIL,
                "client@exemple.fr", "Bienvenue", "Merci pour votre inscription.", Instant.now(), 4);

        ecouteur.recevoir(relance, 2);

        ArgumentCaptor<ResultatTentative> publie = ArgumentCaptor.forClass(ResultatTentative.class);
        verify(publicateurStatuts).publier(publie.capture());
        assertThat(publie.getValue().numeroEssai()).isEqualTo(5);
    }
}
