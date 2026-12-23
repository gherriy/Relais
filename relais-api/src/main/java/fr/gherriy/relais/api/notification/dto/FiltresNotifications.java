package fr.gherriy.relais.api.notification.dto;

import fr.gherriy.relais.api.notification.Canal;
import fr.gherriy.relais.api.notification.StatutNotification;
import jakarta.validation.constraints.Size;

/** Filtres facultatifs de la liste des envois, lus dans les paramètres de l'URL. */
public record FiltresNotifications(
        StatutNotification statut,
        Canal canal,
        @Size(max = 320, message = "La recherche sur le destinataire ne doit pas dépasser 320 caractères")
        String destinataire) {
}
