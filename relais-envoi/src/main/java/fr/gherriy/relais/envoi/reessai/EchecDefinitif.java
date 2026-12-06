package fr.gherriy.relais.envoi.reessai;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.kafka.listener.ConsumerRecordRecoverer;
import org.springframework.kafka.support.serializer.DeserializationException;
import org.springframework.stereotype.Component;

/**
 * Appelé quand un message ne sera plus réessayé : tous les essais ont échoué, ou le message est illisible.
 * C'est ici que l'échec définitif d'un envoi est signalé.
 */
@Component
public class EchecDefinitif implements ConsumerRecordRecoverer {

    private static final Logger log = LoggerFactory.getLogger(EchecDefinitif.class);

    @Override
    public void accept(ConsumerRecord<?, ?> message, Exception erreur) {
        if (estIllisible(erreur)) {
            log.error("Message illisible ignoré : partition={}, offset={}", message.partition(), message.offset());
            return;
        }
        // Seulement le type de l'erreur : le message d'une erreur SMTP peut contenir l'adresse du destinataire.
        log.error("Échec définitif de l'envoi, la notification ne sera plus réessayée : notificationId={}, erreur={}",
                message.key(), NestedExceptionUtils.getMostSpecificCause(erreur).getClass().getSimpleName());
    }

    static boolean estIllisible(Throwable erreur) {
        for (Throwable cause = erreur; cause != null; cause = cause.getCause()) {
            if (cause instanceof DeserializationException) {
                return true;
            }
        }
        return false;
    }
}
