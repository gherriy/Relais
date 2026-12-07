package fr.gherriy.relais.api.notification;

import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class TentativeService {

    private static final Logger log = LoggerFactory.getLogger(TentativeService.class);

    private final NotificationRepository notificationRepository;
    private final TentativeRepository tentativeRepository;

    public TentativeService(NotificationRepository notificationRepository, TentativeRepository tentativeRepository) {
        this.notificationRepository = notificationRepository;
        this.tentativeRepository = tentativeRepository;
    }

    /**
     * Enregistre la tentative reçue de relais-envoi et met à jour le statut de la notification.
     * Un même statut peut arriver deux fois (Kafka livre « au moins une fois ») : le doublon est ignoré.
     */
    @Transactional
    public void enregistrer(ResultatTentative resultat) {
        UUID id = resultat.notificationId();
        Optional<Notification> trouvee = notificationRepository.findById(id);
        if (trouvee.isEmpty()) {
            log.warn("Statut reçu pour une notification inconnue, ignoré : notificationId={}", id);
            return;
        }
        if (tentativeRepository.existsByNotificationIdAndNumero(id, (short) resultat.numeroEssai())) {
            log.info("Statut déjà enregistré, doublon ignoré : notificationId={}, essai={}", id, resultat.numeroEssai());
            return;
        }

        Notification notification = trouvee.get();
        tentativeRepository.save(new Tentative(notification, resultat.numeroEssai(), statutDe(resultat.resultat()),
                resultat.erreur(), resultat.tenteeLe()));
        switch (resultat.resultat()) {
            case ENVOYE -> notification.marquerEnvoyee();
            case ECHEC -> notification.marquerEchec();
            case NOUVEL_ESSAI -> { } // un autre essai va suivre : la notification reste EN_ATTENTE
        }
        log.info("Tentative enregistrée : notificationId={}, essai={}, resultat={}, statut={}",
                id, resultat.numeroEssai(), resultat.resultat(), notification.getStatut());
    }

    private static StatutTentative statutDe(Resultat resultat) {
        return switch (resultat) {
            case ENVOYE -> StatutTentative.SUCCES;
            case NOUVEL_ESSAI, ECHEC -> StatutTentative.ECHEC;
        };
    }
}
