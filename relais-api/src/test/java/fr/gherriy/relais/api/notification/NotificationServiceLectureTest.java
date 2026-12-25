package fr.gherriy.relais.api.notification;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import fr.gherriy.relais.api.cleapi.CleApi;
import fr.gherriy.relais.api.cleapi.CleApiAuthentifiee;
import fr.gherriy.relais.api.cleapi.CleApiRepository;
import fr.gherriy.relais.api.cleapi.Environnement;
import fr.gherriy.relais.api.compte.Compte;
import fr.gherriy.relais.api.commun.dto.PageResponse;
import fr.gherriy.relais.api.compte.CompteRepository;
import fr.gherriy.relais.api.notification.dto.CleUtiliseeResponse;
import fr.gherriy.relais.api.notification.dto.FiltresNotifications;
import fr.gherriy.relais.api.notification.dto.NotificationDetailResponse;
import fr.gherriy.relais.api.notification.dto.NotificationResponse;
import fr.gherriy.relais.api.notification.dto.NotificationResumeResponse;
import fr.gherriy.relais.api.notification.dto.StatistiquesResponse;

/** Lecture d'une notification. Séparé de NotificationServiceTest, dont le @BeforeEach prépare la création. */
@ExtendWith(MockitoExtension.class)
class NotificationServiceLectureTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private CompteRepository compteRepository;

    @Mock
    private CleApiRepository cleApiRepository;

    @Mock
    private ApplicationEventPublisher evenements;

    @InjectMocks
    private NotificationService service;

    private final Compte compte = new Compte("Mon projet", "dev@exemple.fr", "hash-bcrypt");
    private final CleApi cle = new CleApi(compte, "Site web", Environnement.TEST, "rl_test_abcdef", "hash-sha256");
    private final CleApiAuthentifiee application = new CleApiAuthentifiee(cle.getId(), compte.getId(), Environnement.TEST);

    @Test
    void doitRenvoyerLeStatutDUneNotificationDuCompte() {
        Notification notification = new Notification(compte, cle, Canal.EMAIL, "client@exemple.fr",
                "Bienvenue", "Merci pour votre inscription.");
        when(notificationRepository.findByIdAndCompteId(notification.getId(), compte.getId()))
                .thenReturn(Optional.of(notification));

        NotificationResponse reponse = service.trouver(application, notification.getId());

        assertThat(reponse.id()).isEqualTo(notification.getId());
        assertThat(reponse.canal()).isEqualTo(Canal.EMAIL);
        assertThat(reponse.statut()).isEqualTo(StatutNotification.EN_ATTENTE);
        assertThat(reponse.creeLe()).isEqualTo(notification.getCreeLe());
        assertThat(reponse.misAJourLe()).isEqualTo(notification.getMisAJourLe());
    }

    @Test
    void doitRefuserUneNotificationQuiNAppartientPasAuCompte() {
        UUID idAutreCompte = UUID.randomUUID();
        when(notificationRepository.findByIdAndCompteId(idAutreCompte, compte.getId())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.trouver(application, idAutreCompte))
                .isInstanceOf(NotificationIntrouvableException.class);
    }

    @Test
    void doitRenvoyerLeDetailDUneNotificationDuCompte() {
        Notification notification = new Notification(compte, cle, Canal.EMAIL, "client@exemple.fr",
                "Bienvenue", "Merci pour votre inscription.");
        when(notificationRepository.findDetailByIdAndCompteId(notification.getId(), compte.getId()))
                .thenReturn(Optional.of(notification));

        NotificationDetailResponse detail = service.detail(compte.getId(), notification.getId());

        assertThat(detail.id()).isEqualTo(notification.getId());
        assertThat(detail.destinataire()).isEqualTo("client@exemple.fr");
        assertThat(detail.sujet()).isEqualTo("Bienvenue");
        assertThat(detail.contenu()).isEqualTo("Merci pour votre inscription.");
        assertThat(detail.statut()).isEqualTo(StatutNotification.EN_ATTENTE);
        assertThat(detail.cle()).isEqualTo(new CleUtiliseeResponse("Site web", "rl_test_abcdef"));
        assertThat(detail.tentatives()).isEmpty();
    }

    @Test
    void doitRefuserLeDetailDUneNotificationQuiNAppartientPasAuCompte() {
        UUID idAutreCompte = UUID.randomUUID();
        when(notificationRepository.findDetailByIdAndCompteId(idAutreCompte, compte.getId())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.detail(compte.getId(), idAutreCompte))
                .isInstanceOf(NotificationIntrouvableException.class);
    }

    @Test
    void doitListerLesPlusRecentesDAbordEnIgnorantLeTriDemande() {
        Notification notification = new Notification(compte, cle, Canal.EMAIL, "client@exemple.fr",
                "Bienvenue", "Merci pour votre inscription.");
        when(notificationRepository.findAll(ArgumentMatchers.<Specification<Notification>>any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(notification), PageRequest.of(0, 20), 1));

        PageResponse<NotificationResumeResponse> page = service.lister(compte.getId(),
                new FiltresNotifications(null, null, null), PageRequest.of(0, 20, Sort.by("destinataire")));

        ArgumentCaptor<Pageable> demande = ArgumentCaptor.forClass(Pageable.class);
        verify(notificationRepository).findAll(ArgumentMatchers.<Specification<Notification>>any(), demande.capture());
        assertThat(demande.getValue().getSort())
                .isEqualTo(Sort.by(Sort.Order.desc("creeLe"), Sort.Order.desc("id")));
        assertThat(page.contenu()).extracting(NotificationResumeResponse::id).containsExactly(notification.getId());
        assertThat(page.totalElements()).isEqualTo(1);
    }

    @Test
    void doitCompterLesEnvoisParStatutEtMettreZeroPourUnStatutAbsent() {
        Instant minuit = Instant.parse("2026-12-24T23:00:00Z");
        when(notificationRepository.compterParStatut(compte.getId(), minuit)).thenReturn(List.of(
                new NombreParStatut(StatutNotification.ENVOYEE, 12), new NombreParStatut(StatutNotification.ECHEC, 2)));

        StatistiquesResponse statistiques = service.statistiques(compte.getId(), minuit);

        assertThat(statistiques).isEqualTo(new StatistiquesResponse(12, 0, 2));
    }
}
