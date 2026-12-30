package fr.gherriy.relais.envoi.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import fr.gherriy.relais.envoi.email.EnvoyeurEmail;
import fr.gherriy.relais.envoi.statut.PublicateurStatuts;
import fr.gherriy.relais.envoi.statut.ResultatTentative;

/**
 * Lit les demandes publiées par relais-api et envoie l'email. Une exception empêche la validation
 * de l'offset : le message n'est pas marqué comme lu.
 */
@Component
public class EcouteurNotifications {

    public static final String TOPIC_NOTIFICATIONS_DEMANDEES = "notifications.demandees";

    private static final Logger log = LoggerFactory.getLogger(EcouteurNotifications.class);

    private final EnvoyeurEmail envoyeurEmail;
    private final PublicateurStatuts publicateurStatuts;


    public EcouteurNotifications(EnvoyeurEmail envoyeurEmail, PublicateurStatuts publicateurStatuts) {
        this.envoyeurEmail = envoyeurEmail;
        this.publicateurStatuts = publicateurStatuts;
    }

    @KafkaListener(topics = TOPIC_NOTIFICATIONS_DEMANDEES)
    public void recevoir(NotificationDemandee notification, @Header(KafkaHeaders.DELIVERY_ATTEMPT) int essai) {
        log.debug("Notification reçue : {}, essai={}", notification, essai);
        envoyeurEmail.envoyer(notification);
        publicateurStatuts.publier(
                ResultatTentative.envoye(notification.notificationId(), notification.numeroTentative(essai)));

    }
}
