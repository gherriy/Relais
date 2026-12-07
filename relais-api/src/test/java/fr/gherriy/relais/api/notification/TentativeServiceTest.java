package fr.gherriy.relais.api.notification;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import fr.gherriy.relais.api.cleapi.CleApi;
import fr.gherriy.relais.api.cleapi.Environnement;
import fr.gherriy.relais.api.compte.Compte;

@ExtendWith(MockitoExtension.class)
class TentativeServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private TentativeRepository tentativeRepository;

    @InjectMocks
    private TentativeService service;

    private final Compte compte = new Compte("Mon projet", "dev@exemple.fr", "hash-bcrypt");
    private final CleApi cle = new CleApi(compte, "Site web", Environnement.TEST, "rl_test_abcdef", "hash-sha256");
    private final Notification notification = new Notification(compte, cle, Canal.EMAIL, "client@exemple.fr",
            "Bienvenue", "Merci pour votre inscription.");
    private final Instant tenteeLe = Instant.parse("2026-12-07T10:00:00Z");

    @Test
    void doitEnregistrerUneTentativeReussieEtMarquerLaNotificationEnvoyee() {
        notificationExiste();

        service.enregistrer(resultat(1, Resultat.ENVOYE, null));

        Tentative tentative = tentativeEnregistree();
        assertThat(tentative.getNotification()).isSameAs(notification);
        assertThat(tentative.getNumero()).isEqualTo((short) 1);
        assertThat(tentative.getStatut()).isEqualTo(StatutTentative.SUCCES);
        assertThat(tentative.getMessageErreur()).isNull();
        assertThat(tentative.getTenteeLe()).isEqualTo(tenteeLe);
        assertThat(notification.getStatut()).isEqualTo(StatutNotification.ENVOYEE);
    }

    @Test
    void doitEnregistrerUnEssaiRateSansChangerLeStatutDeLaNotification() {
        notificationExiste();

        service.enregistrer(resultat(1, Resultat.NOUVEL_ESSAI, "MailSendException"));

        Tentative tentative = tentativeEnregistree();
        assertThat(tentative.getStatut()).isEqualTo(StatutTentative.ECHEC);
        assertThat(tentative.getMessageErreur()).isEqualTo("MailSendException");
        assertThat(notification.getStatut()).isEqualTo(StatutNotification.EN_ATTENTE);
    }

    @Test
    void doitMarquerLaNotificationEnEchecApresLeDernierEssai() {
        notificationExiste();

        service.enregistrer(resultat(3, Resultat.ECHEC, "MailSendException"));

        Tentative tentative = tentativeEnregistree();
        assertThat(tentative.getNumero()).isEqualTo((short) 3);
        assertThat(tentative.getStatut()).isEqualTo(StatutTentative.ECHEC);
        assertThat(notification.getStatut()).isEqualTo(StatutNotification.ECHEC);
    }

    @Test
    void doitIgnorerUnStatutDejaEnregistre() {
        notificationExiste();
        when(tentativeRepository.existsByNotificationIdAndNumero(notification.getId(), (short) 1)).thenReturn(true);

        service.enregistrer(resultat(1, Resultat.ENVOYE, null));

        verify(tentativeRepository, never()).save(any());
        assertThat(notification.getStatut()).isEqualTo(StatutNotification.EN_ATTENTE);
    }

    @Test
    void doitIgnorerUnStatutPourUneNotificationInconnue() {
        UUID inconnue = UUID.randomUUID();
        when(notificationRepository.findById(inconnue)).thenReturn(Optional.empty());

        service.enregistrer(new ResultatTentative(inconnue, 1, Resultat.ENVOYE, null, tenteeLe));

        verify(tentativeRepository, never()).save(any());
    }

    private void notificationExiste() {
        when(notificationRepository.findById(notification.getId())).thenReturn(Optional.of(notification));
    }

    private ResultatTentative resultat(int essai, Resultat resultat, String erreur) {
        return new ResultatTentative(notification.getId(), essai, resultat, erreur, tenteeLe);
    }

    private Tentative tentativeEnregistree() {
        ArgumentCaptor<Tentative> captee = ArgumentCaptor.forClass(Tentative.class);
        verify(tentativeRepository).save(captee.capture());
        return captee.getValue();
    }
}
