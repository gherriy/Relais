package fr.gherriy.relais.api.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import static fr.gherriy.relais.api.notification.NotificationKafkaConfig.TOPIC_NOTIFICATIONS_DEMANDEES;

/**
 * Publie la notification dans Kafka une fois la transaction validée : Kafka ne reçoit jamais
 * l'id d'une notification absente de la base.
 */
@Component
public class PublicateurNotifications {

    private static final Logger log = LoggerFactory.getLogger(PublicateurNotifications.class);

    private final KafkaTemplate<String, NotificationDemandee> kafkaTemplate;

    public PublicateurNotifications(KafkaTemplate<String, NotificationDemandee> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publier(NotificationDemandee message) {
        String cle = message.notificationId().toString();
        try {
            kafkaTemplate.send(TOPIC_NOTIFICATIONS_DEMANDEES, cle, message)
                    .whenComplete((resultat, erreur) -> {
                        if (erreur != null) {
                            signalerEchec(message, erreur);
                        } else {
                            log.debug("Notification publiée : notificationId={}, partition={}, offset={}", cle,
                                    resultat.getRecordMetadata().partition(), resultat.getRecordMetadata().offset());
                        }
                    });
        } catch (RuntimeException erreur) {
            signalerEchec(message, erreur);
        }
    }

    private static void signalerEchec(NotificationDemandee message, Throwable erreur) {
        log.error("Échec de publication dans Kafka, la notification reste EN_ATTENTE : notificationId={}",
                message.notificationId(), erreur);
    }
}
