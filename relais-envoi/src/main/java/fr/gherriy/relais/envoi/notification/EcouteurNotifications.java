package fr.gherriy.relais.envoi.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import fr.gherriy.relais.envoi.email.EnvoyeurEmail;

/**
 * Lit les demandes publiées par relais-api et envoie l'email. Une exception empêche la validation
 * de l'offset : le message n'est pas marqué comme lu.
 */
@Component
public class EcouteurNotifications {

    public static final String TOPIC_NOTIFICATIONS_DEMANDEES = "notifications.demandees";

    private static final Logger log = LoggerFactory.getLogger(EcouteurNotifications.class);

    private final EnvoyeurEmail envoyeurEmail;

    public EcouteurNotifications(EnvoyeurEmail envoyeurEmail) {
        this.envoyeurEmail = envoyeurEmail;
    }

    @KafkaListener(topics = TOPIC_NOTIFICATIONS_DEMANDEES)
    public void recevoir(NotificationDemandee notification) {
        log.debug("Notification reçue : {}", notification);
        envoyeurEmail.envoyer(notification);
    }
}
