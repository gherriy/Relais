package fr.gherriy.relais.envoi.reessai;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.kafka.listener.RetryListener;
import org.springframework.stereotype.Component;

import fr.gherriy.relais.envoi.notification.NotificationDemandee;
import fr.gherriy.relais.envoi.statut.PublicateurStatuts;
import fr.gherriy.relais.envoi.statut.ResultatTentative;

/**
 * Appelé après chaque essai raté, le dernier compris. Publie NOUVEL_ESSAI seulement si un autre essai va suivre :
 * après le dernier, c'est EchecDefinitif qui publie ECHEC.
 */
@Component
public class EssaiEchoue implements RetryListener {

    private static final Logger log = LoggerFactory.getLogger(EssaiEchoue.class);

    private final ReessaisProperties reessais;
    private final PublicateurStatuts publicateurStatuts;

    public EssaiEchoue(ReessaisProperties reessais, PublicateurStatuts publicateurStatuts) {
        this.reessais = reessais;
        this.publicateurStatuts = publicateurStatuts;
    }

    @Override
    public void failedDelivery(ConsumerRecord<?, ?> message, Exception erreur, int essai) {
        if (EchecDefinitif.estIllisible(erreur)) {
            return; // jamais réessayé : EchecDefinitif le signale comme message illisible
        }
        String typeErreur = NestedExceptionUtils.getMostSpecificCause(erreur).getClass().getSimpleName();
        log.warn("Essai {} échoué : notificationId={}, erreur={}", essai, message.key(), typeErreur);

        boolean unAutreEssaiVaSuivre = essai < reessais.essais();
        if (unAutreEssaiVaSuivre && message.value() instanceof NotificationDemandee notification) {
            publicateurStatuts.publier(ResultatTentative.nouvelEssai(notification.notificationId(),
                    notification.numeroTentative(essai), typeErreur));
        }
    }
}
