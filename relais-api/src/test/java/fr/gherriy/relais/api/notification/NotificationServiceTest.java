package fr.gherriy.relais.api.notification;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.Map;

import fr.gherriy.relais.api.cleapi.CleApi;
import fr.gherriy.relais.api.cleapi.CleApiAuthentifiee;
import fr.gherriy.relais.api.cleapi.CleApiRepository;
import fr.gherriy.relais.api.cleapi.Environnement;
import fr.gherriy.relais.api.compte.Compte;
import fr.gherriy.relais.api.compte.CompteRepository;
import fr.gherriy.relais.api.modele.ModeleRendu;
import fr.gherriy.relais.api.modele.ModeleService;
import fr.gherriy.relais.api.notification.dto.CreationNotificationRequest;
import fr.gherriy.relais.api.notification.dto.NotificationAccepteeResponse;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private CompteRepository compteRepository;

    @Mock
    private CleApiRepository cleApiRepository;

    @Mock
    private ModeleService modeleService;

    @Mock
    private ApplicationEventPublisher evenements;

    @InjectMocks
    private NotificationService service;

    private final Compte compte = new Compte("Mon projet", "dev@exemple.fr", "hash-bcrypt");
    private final CleApi cle = new CleApi(compte, "Site web", Environnement.TEST, "rl_test_abcdef", "hash-sha256");
    private final CleApiAuthentifiee application = new CleApiAuthentifiee(cle.getId(), compte.getId(), Environnement.TEST);
    private final CreationNotificationRequest demande = new CreationNotificationRequest(Canal.EMAIL,
            " client@exemple.fr ", " Bienvenue ", "Merci pour votre inscription.", null, null);

    @BeforeEach
    void preparer() {
        when(compteRepository.getReferenceById(compte.getId())).thenReturn(compte);
        when(cleApiRepository.getReferenceById(cle.getId())).thenReturn(cle);
        when(notificationRepository.save(any(Notification.class))).thenAnswer(appel -> appel.getArgument(0));
    }

    @Test
    void doitEnregistrerLaNotificationEnAttentePourLeCompteEtLaCle() {
        service.creer(application, demande);

        ArgumentCaptor<Notification> captee = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captee.capture());
        Notification notification = captee.getValue();
        assertThat(notification.getCompte()).isSameAs(compte);
        assertThat(notification.getCleApi()).isSameAs(cle);
        assertThat(notification.getStatut()).isEqualTo(StatutNotification.EN_ATTENTE);
        assertThat(notification.getDestinataire()).isEqualTo("client@exemple.fr");
        assertThat(notification.getSujet()).isEqualTo("Bienvenue");
    }

    @Test
    void doitAnnoncerUnMessageAvecToutCeQuIlFautPourEnvoyerLEmail() {
        NotificationAccepteeResponse reponse = service.creer(application, demande);

        ArgumentCaptor<NotificationDemandee> capte = ArgumentCaptor.forClass(NotificationDemandee.class);
        verify(evenements).publishEvent(capte.capture());
        NotificationDemandee message = capte.getValue();
        assertThat(message.notificationId()).isEqualTo(reponse.id());
        assertThat(message.compteId()).isEqualTo(compte.getId());
        assertThat(message.canal()).isEqualTo(Canal.EMAIL);
        assertThat(message.destinataire()).isEqualTo("client@exemple.fr");
        assertThat(message.sujet()).isEqualTo("Bienvenue");
        assertThat(message.contenu()).isEqualTo("Merci pour votre inscription.");
    }

    @Test
    void doitRenvoyerLIdEtLeStatutEnAttente() {
        NotificationAccepteeResponse reponse = service.creer(application, demande);

        assertThat(reponse.id()).isNotNull();
        assertThat(reponse.statut()).isEqualTo(StatutNotification.EN_ATTENTE);
    }

    @Test
    void doitEnvoyerLeTexteSansPasserParLesModelesQuandIlEstFourni() {
        service.creer(application, demande);

        verifyNoInteractions(modeleService);
    }

    @Test
    void doitEnregistrerLeTexteDuModeleAvecLesVariablesRemplacees() {
        Map<String, String> variables = Map.of("prenom", "Karim");
        CreationNotificationRequest avecModele = new CreationNotificationRequest(Canal.EMAIL, "client@exemple.fr",
                null, null, "bienvenue", variables);
        when(modeleService.rendre(compte.getId(), "bienvenue", variables))
                .thenReturn(new ModeleRendu("Bienvenue Karim", "Bonjour Karim, merci."));

        service.creer(application, avecModele);

        ArgumentCaptor<Notification> captee = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captee.capture());
        assertThat(captee.getValue().getSujet()).isEqualTo("Bienvenue Karim");
        assertThat(captee.getValue().getContenu()).isEqualTo("Bonjour Karim, merci.");
    }
}
