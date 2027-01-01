package fr.gherriy.relais.envoi.reessai;

import java.util.Optional;
import java.util.UUID;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.kafka.listener.ConsumerRecordRecoverer;
import org.springframework.kafka.support.serializer.DeserializationException;
import org.springframework.stereotype.Component;

import fr.gherriy.relais.envoi.notification.NotificationDemandee;
import fr.gherriy.relais.envoi.statut.PublicateurStatuts;
import fr.gherriy.relais.envoi.statut.ResultatTentative;

/**
 * Appelé quand un message ne sera plus réessayé : tous les essais ont échoué, ou le message est illisible.
 * C'est ici que l'échec définitif d'un envoi est signalé.
 */
@Component
public class EchecDefinitif implements ConsumerRecordRecoverer {

    private static final Logger log = LoggerFactory.getLogger(EchecDefinitif.class);

    static final String MESSAGE_ILLISIBLE = "MessageIllisible";

    private final ReessaisProperties reessais;
    private final PublicateurStatuts publicateurStatuts;

    public EchecDefinitif(ReessaisProperties reessais, PublicateurStatuts publicateurStatuts) {
        this.reessais = reessais;
        this.publicateurStatuts = publicateurStatuts;
    }

    @Override
    public void accept(ConsumerRecord<?, ?> message, Exception erreur) {
        if (estIllisible(erreur)) {
            log.error("Message illisible ignoré : partition={}, offset={}", message.partition(), message.offset());
            idDepuisLaCle(message).ifPresent(id ->
                    publicateurStatuts.publier(ResultatTentative.echec(id, 1, MESSAGE_ILLISIBLE)));
            return;
        }
        // Seulement le type de l'erreur : le message d'une erreur SMTP peut contenir l'adresse du destinataire.
        String typeErreur = NestedExceptionUtils.getMostSpecificCause(erreur).getClass().getSimpleName();
        log.error("Échec définitif de l'envoi, la notification ne sera plus réessayée : notificationId={}, erreur={}",
                message.key(), typeErreur);
        if (message.value() instanceof NotificationDemandee notification) {
            publicateurStatuts.publier(
                    ResultatTentative.echec(notification.notificationId(),
                            notification.numeroTentative(reessais.essais()), typeErreur));
        }
    }

    static boolean estIllisible(Throwable erreur) {
        for (Throwable cause = erreur; cause != null; cause = cause.getCause()) {
            if (cause instanceof DeserializationException) {
                return true;
            }
        }
        return false;
    }

    /** Le contenu est illisible, mais la clé (l'id de la notification) peut encore l'être. */
    private static Optional<UUID> idDepuisLaCle(ConsumerRecord<?, ?> message) {
        if (message.key() instanceof String cle) {
            try {
                return Optional.of(UUID.fromString(cle));
            } catch (IllegalArgumentException cleInvalide) {
                return Optional.empty();
            }
        }
        return Optional.empty();
    }
}
