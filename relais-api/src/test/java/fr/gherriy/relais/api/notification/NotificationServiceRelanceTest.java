package fr.gherriy.relais.api.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import fr.gherriy.relais.api.cleapi.CleApi;
import fr.gherriy.relais.api.cleapi.CleApiRepository;
import fr.gherriy.relais.api.cleapi.Environnement;
import fr.gherriy.relais.api.compte.Compte;
import fr.gherriy.relais.api.compte.CompteRepository;
import fr.gherriy.relais.api.notification.dto.NotificationAccepteeResponse;

@ExtendWith(MockitoExtension.class)
class NotificationServiceRelanceTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private CompteRepository compteRepository;

    @Mock
    private CleApiRepository cleApiRepository;

    @Mock
    private TentativeRepository tentativeRepository;

    @Mock
    private ApplicationEventPublisher evenements;

    @InjectMocks
    private NotificationService service;

    private final Compte compte = new Compte("Mon projet", "dev@exemple.fr", "hash-bcrypt");
    private final CleApi cle = new CleApi(compte, "Site web", Environnement.TEST, "rl_test_abcdef", "hash-sha256");
    private final Notification notification = new Notification(compte, cle, Canal.EMAIL, "client@exemple.fr",
            "Bienvenue", "Merci pour votre inscription.");
    private final UUID id = notification.getId();
    private final UUID compteId = compte.getId();

    @Test
    void doitRepublierLEnvoiEnContinuantLaNumerotationDesTentatives() {
        when(notificationRepository.relancerSiEnEchec(eq(id), eq(compteId), any(Instant.class))).thenReturn(1);
        when(notificationRepository.findByIdAndCompteId(id, compteId)).thenReturn(Optional.of(notification));
        when(tentativeRepository.dernierNumero(id)).thenReturn(Optional.of((short) 3));

        NotificationAccepteeResponse reponse = service.relancer(compteId, id);

        assertThat(reponse.id()).isEqualTo(id);
        ArgumentCaptor<NotificationDemandee> publie = ArgumentCaptor.forClass(NotificationDemandee.class);
        verify(evenements).publishEvent(publie.capture());
        assertThat(publie.getValue().notificationId()).isEqualTo(id);
        assertThat(publie.getValue().destinataire()).isEqualTo("client@exemple.fr");
        assertThat(publie.getValue().premierEssai()).isEqualTo(4);
    }

    @Test
    void doitCommencerA1QuandLEnvoiNAAucuneTentative() {
        when(notificationRepository.relancerSiEnEchec(eq(id), eq(compteId), any(Instant.class))).thenReturn(1);
        when(notificationRepository.findByIdAndCompteId(id, compteId)).thenReturn(Optional.of(notification));
        when(tentativeRepository.dernierNumero(id)).thenReturn(Optional.empty());

        service.relancer(compteId, id);

        ArgumentCaptor<NotificationDemandee> publie = ArgumentCaptor.forClass(NotificationDemandee.class);
        verify(evenements).publishEvent(publie.capture());
        assertThat(publie.getValue().premierEssai()).isEqualTo(1);
    }

    @Test
    void doitRefuserDeRelancerUnEnvoiQuiNEstPasEnEchec() {
        when(notificationRepository.relancerSiEnEchec(eq(id), eq(compteId), any(Instant.class))).thenReturn(0);
        when(notificationRepository.existsByIdAndCompteId(id, compteId)).thenReturn(true);

        assertThatThrownBy(() -> service.relancer(compteId, id)).isInstanceOf(NotificationPasEnEchecException.class);
        verifyNoInteractions(evenements);
    }

    @Test
    void doitTraiterLEnvoiDUnAutreCompteCommeIntrouvable() {
        UUID autreCompte = UUID.randomUUID();
        when(notificationRepository.relancerSiEnEchec(eq(id), eq(autreCompte), any(Instant.class))).thenReturn(0);
        when(notificationRepository.existsByIdAndCompteId(id, autreCompte)).thenReturn(false);

        assertThatThrownBy(() -> service.relancer(autreCompte, id))
                .isInstanceOf(NotificationIntrouvableException.class);
        verifyNoInteractions(evenements);
    }
}
