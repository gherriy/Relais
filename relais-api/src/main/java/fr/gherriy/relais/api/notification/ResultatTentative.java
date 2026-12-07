package fr.gherriy.relais.api.notification;

import java.time.Instant;
import java.util.UUID;

/**
 * Message lu sur notifications.statuts : le résultat d'une tentative d'envoi faite par relais-envoi.
 * Les noms des champs forment le contrat JSON avec relais-envoi : ils doivent rester identiques des deux côtés.
 */
public record ResultatTentative(
        UUID notificationId,
        int numeroEssai,
        Resultat resultat,
        String erreur,
        Instant tenteeLe) {
}
