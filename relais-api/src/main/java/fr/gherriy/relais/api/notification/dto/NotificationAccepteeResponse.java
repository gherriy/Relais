package fr.gherriy.relais.api.notification.dto;

import java.util.UUID;

import fr.gherriy.relais.api.notification.Notification;
import fr.gherriy.relais.api.notification.StatutNotification;

public record NotificationAccepteeResponse(UUID id, StatutNotification statut) {

    public static NotificationAccepteeResponse depuis(Notification notification) {
        return new NotificationAccepteeResponse(notification.getId(), notification.getStatut());
    }
}
