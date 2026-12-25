package fr.gherriy.relais.api.notification.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import fr.gherriy.relais.api.notification.Canal;
import fr.gherriy.relais.api.notification.Notification;
import fr.gherriy.relais.api.notification.StatutNotification;

/**
 * Détail d'un envoi pour le tableau de bord : la requête reçue (avec le contenu), la clé d'API utilisée
 * et l'historique des tentatives.
 */
public record NotificationDetailResponse(UUID id, Canal canal, String destinataire, String sujet, String contenu,
        StatutNotification statut, Instant creeLe, Instant misAJourLe, CleUtiliseeResponse cle,
        List<TentativeResponse> tentatives) {

    public static NotificationDetailResponse depuis(Notification notification) {
        return new NotificationDetailResponse(notification.getId(), notification.getCanal(),
                notification.getDestinataire(), notification.getSujet(), notification.getContenu(),
                notification.getStatut(), notification.getCreeLe(), notification.getMisAJourLe(),
                CleUtiliseeResponse.depuis(notification.getCleApi()),
                notification.getTentatives().stream().map(TentativeResponse::depuis).toList());
    }
}
