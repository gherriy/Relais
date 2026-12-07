package fr.gherriy.relais.envoi.statut;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import static fr.gherriy.relais.envoi.statut.StatutKafkaConfig.TOPIC_NOTIFICATIONS_STATUTS;

/**
 * Publie le résultat de chaque tentative d'envoi sur notifications.statuts, pour que relais-api
 * garde l'historique et mette à jour le statut de la notification.
 */
@Component
public class PublicateurStatuts {

    private static final Logger log = LoggerFactory.getLogger(PublicateurStatuts.class);

    private final KafkaTemplate<String, ResultatTentative> kafkaTemplate;

    public PublicateurStatuts(KafkaTemplate<String, ResultatTentative> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publier(ResultatTentative resultat) {
        String cle = resultat.notificationId().toString();
        try {
            kafkaTemplate.send(TOPIC_NOTIFICATIONS_STATUTS, cle, resultat)
                    .whenComplete((envoi, erreur) -> {
                        if (erreur != null) {
                            signalerEchec(resultat, erreur);
                        } else {
                            log.debug("Statut publié : notificationId={}, essai={}, resultat={}", cle,
                                    resultat.numeroEssai(), resultat.resultat());
                        }
                    });
        } catch (RuntimeException erreur) {
            signalerEchec(resultat, erreur);
        }
    }

    private static void signalerEchec(ResultatTentative resultat, Throwable erreur) {
        log.error("Échec de publication du statut, relais-api ne le recevra pas : notificationId={}, essai={}, resultat={}",
                resultat.notificationId(), resultat.numeroEssai(), resultat.resultat(), erreur);
    }
}
