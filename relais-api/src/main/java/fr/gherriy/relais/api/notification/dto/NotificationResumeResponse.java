package fr.gherriy.relais.api.notification.dto;

import java.time.Instant;
import java.util.UUID;

import fr.gherriy.relais.api.notification.Canal;
import fr.gherriy.relais.api.notification.Notification;
import fr.gherriy.relais.api.notification.StatutNotification;

/** Une ligne de la liste des envois : sans les tentatives, pour ne charger aucune relation. */
public record NotificationResumeResponse(UUID id, Canal canal, String destinataire, String sujet,
        StatutNotification statut, Instant creeLe, Instant misAJourLe) {

    public static NotificationResumeResponse depuis(Notification notification) {
        return new NotificationResumeResponse(notification.getId(), notification.getCanal(),
                notification.getDestinataire(), notification.getSujet(), notification.getStatut(),
                notification.getCreeLe(), notification.getMisAJourLe());
    }
}
