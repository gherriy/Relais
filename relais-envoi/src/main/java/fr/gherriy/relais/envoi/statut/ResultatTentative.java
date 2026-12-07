package fr.gherriy.relais.envoi.statut;

import java.time.Instant;
import java.util.UUID;

/**
 * Résultat d'une tentative d'envoi, publié sur notifications.statuts.
 * relais-api le lit pour enregistrer la tentative et mettre à jour le statut de la notification.
 */
public record ResultatTentative(
        UUID notificationId,
        int numeroEssai,
        Resultat resultat,
        String erreur,
        Instant tenteeLe) {

    public static ResultatTentative envoye(UUID notificationId, int numeroEssai) {
        return new ResultatTentative(notificationId, numeroEssai, Resultat.ENVOYE, null, Instant.now());
    }

    public static ResultatTentative nouvelEssai(UUID notificationId, int numeroEssai, String erreur) {
        return new ResultatTentative(notificationId, numeroEssai, Resultat.NOUVEL_ESSAI, erreur, Instant.now());
    }

    public static ResultatTentative echec(UUID notificationId, int numeroEssai, String erreur) {
        return new ResultatTentative(notificationId, numeroEssai, Resultat.ECHEC, erreur, Instant.now());
    }
}
