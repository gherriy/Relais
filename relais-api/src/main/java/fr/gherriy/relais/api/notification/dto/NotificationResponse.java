package fr.gherriy.relais.api.notification.dto;

import java.time.Instant;
import java.util.UUID;

import fr.gherriy.relais.api.notification.Canal;
import fr.gherriy.relais.api.notification.Notification;
import fr.gherriy.relais.api.notification.StatutNotification;

/** Suivi d'une notification par l'application cliente : son statut, sans adresse ni contenu. */
public record NotificationResponse(UUID id, Canal canal, StatutNotification statut, Instant creeLe, Instant misAJourLe) {

    public static NotificationResponse depuis(Notification notification) {
        return new NotificationResponse(notification.getId(), notification.getCanal(), notification.getStatut(),
                notification.getCreeLe(), notification.getMisAJourLe());
    }
}
