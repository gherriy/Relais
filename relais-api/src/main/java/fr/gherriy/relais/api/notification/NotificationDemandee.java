package fr.gherriy.relais.api.notification;

import java.time.Instant;
import java.util.UUID;

/**
 * Message publié sur le topic notifications.demandees. Il contient tout ce dont relais-envoi
 * a besoin pour envoyer l'email, sans accès à la base de relais-api.
 */
public record NotificationDemandee(
        UUID notificationId,
        UUID compteId,
        Canal canal,
        String destinataire,
        String sujet,
        String contenu,
        Instant creeLe) {
    public static NotificationDemandee depuis(Notification notification) {
        return new NotificationDemandee(notification.getId(), notification.getCompte().getId(),
            notification.getCanal(), notification.getDestinataire(), notification.getSujet(),
            notification.getContenu(), notification.getCreeLe());
    }

    // Le destinataire et le contenu ne doivent jamais apparaître dans les logs.

    @Override
    public String toString() {
        return "NotificationDemandee[notificationId=" + notificationId + ", compteId=" + compteId
                + ", canal=" + canal + "]";
    }
}
