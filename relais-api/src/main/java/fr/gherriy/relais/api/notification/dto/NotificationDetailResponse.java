package fr.gherriy.relais.api.notification.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import fr.gherriy.relais.api.notification.Canal;
import fr.gherriy.relais.api.notification.Notification;
import fr.gherriy.relais.api.notification.StatutNotification;

/** Détail d'un envoi pour le tableau de bord : la notification et l'historique de ses tentatives. */
public record NotificationDetailResponse(UUID id, Canal canal, String destinataire, String sujet,
        StatutNotification statut, Instant creeLe, Instant misAJourLe, List<TentativeResponse> tentatives) {

    public static NotificationDetailResponse depuis(Notification notification) {
        return new NotificationDetailResponse(notification.getId(), notification.getCanal(),
                notification.getDestinataire(), notification.getSujet(), notification.getStatut(),
                notification.getCreeLe(), notification.getMisAJourLe(),
                notification.getTentatives().stream().map(TentativeResponse::depuis).toList());
    }
}
