package fr.gherriy.relais.envoi.notification;

import java.time.Instant;
import java.util.UUID;

public record NotificationDemandee(
        UUID notificationId,
        UUID compteId,
        Canal canal,
        String destinataire,
        String sujet,
        String contenu,
        Instant creeLe) {

    @Override
    public String toString() {
        return "NotificationDemandee[notificationId=" + notificationId + ", compteId=" + compteId
                + ", canal=" + canal + "]";
    }
}
