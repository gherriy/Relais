package fr.gherriy.relais.api.notification;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import fr.gherriy.relais.api.cleapi.CleApi;
import fr.gherriy.relais.api.cleapi.CleApiAuthentifiee;
import fr.gherriy.relais.api.cleapi.CleApiRepository;
import fr.gherriy.relais.api.cleapi.Environnement;
import fr.gherriy.relais.api.compte.Compte;
import fr.gherriy.relais.api.compte.CompteRepository;
import fr.gherriy.relais.api.notification.dto.NotificationResponse;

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
}
