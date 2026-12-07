package fr.gherriy.relais.api.notification;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import fr.gherriy.relais.api.cleapi.CleApi;
import fr.gherriy.relais.api.cleapi.CleApiAuthentifiee;
import fr.gherriy.relais.api.cleapi.CleApiRepository;
import fr.gherriy.relais.api.compte.Compte;
import fr.gherriy.relais.api.compte.CompteRepository;
import fr.gherriy.relais.api.notification.dto.CreationNotificationRequest;
import fr.gherriy.relais.api.notification.dto.NotificationAccepteeResponse;
import fr.gherriy.relais.api.notification.dto.NotificationResponse;

@Service
@Transactional(readOnly = true)
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notificationRepository;
    private final CompteRepository compteRepository;
    private final CleApiRepository cleApiRepository;
    private final ApplicationEventPublisher evenements;

    public NotificationService(NotificationRepository notificationRepository, CompteRepository compteRepository,
            CleApiRepository cleApiRepository, ApplicationEventPublisher evenements) {
        this.notificationRepository = notificationRepository;
        this.compteRepository = compteRepository;
        this.cleApiRepository = cleApiRepository;
        this.evenements = evenements;
    }

    /**
     * Enregistre la notification, puis annonce l'événement. La publication dans Kafka n'a lieu
     * qu'après le commit (voir PublicateurNotifications).
     */
    @Transactional
    public NotificationAccepteeResponse creer(CleApiAuthentifiee application, CreationNotificationRequest demande) {
        Compte compte = compteRepository.getReferenceById(application.compteId());
        CleApi cle = cleApiRepository.getReferenceById(application.cleId());
        Notification notification = notificationRepository.save(new Notification(compte, cle, demande.canal(),
                demande.destinataire().trim(), demande.sujet().trim(), demande.contenu()));

        evenements.publishEvent(NotificationDemandee.depuis(notification));
        log.info("Notification acceptée : compteId={}, notificationId={}, canal={}",
                application.compteId(), notification.getId(), notification.getCanal());
        return NotificationAccepteeResponse.depuis(notification);
    }

    /** Cherche la notification dans le compte de l'application : celle d'un autre compte est « introuvable ». */
    public NotificationResponse trouver(CleApiAuthentifiee application, UUID id) {
        return notificationRepository.findByIdAndCompteId(id, application.compteId())
                .map(NotificationResponse::depuis)
                .orElseThrow(NotificationIntrouvableException::new);
    }
}
