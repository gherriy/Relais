package fr.gherriy.relais.api.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import static fr.gherriy.relais.api.notification.NotificationKafkaConfig.TOPIC_NOTIFICATIONS_STATUTS;

/**
 * Lit les résultats publiés par relais-envoi. Une exception (base indisponible, par exemple) empêche
 * la validation de l'offset : le statut sera relu.
 */
@Component
public class EcouteurStatuts {

    private static final Logger log = LoggerFactory.getLogger(EcouteurStatuts.class);

    private final TentativeService tentativeService;

    public EcouteurStatuts(TentativeService tentativeService) {
        this.tentativeService = tentativeService;
    }

    @KafkaListener(topics = TOPIC_NOTIFICATIONS_STATUTS)
    public void recevoir(ResultatTentative resultat) {
        log.debug("Statut reçu : notificationId={}, essai={}, resultat={}",
                resultat.notificationId(), resultat.numeroEssai(), resultat.resultat());
        tentativeService.enregistrer(resultat);
    }
}
