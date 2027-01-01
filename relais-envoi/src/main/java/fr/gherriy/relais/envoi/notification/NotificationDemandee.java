package fr.gherriy.relais.envoi.notification;

import java.time.Instant;
import java.util.UUID;

/**
 * Message lu sur notifications.demandees. premierEssai est le numéro de la première tentative de ce message :
 * 1 pour un premier envoi, 4 pour la première relance, etc.
 */
public record NotificationDemandee(
        UUID notificationId,
        UUID compteId,
        Canal canal,
        String destinataire,
        String sujet,
        String contenu,
        Instant creeLe,
        Integer premierEssai) {

    /**
     * Un message publié avant REL-34 n'a pas de premierEssai : sa numérotation commence à 1. Integer et non int,
     * car Jackson 3 refuse par défaut un int absent du JSON.
     */
    public NotificationDemandee {
        if (premierEssai == null || premierEssai < 1) {
            premierEssai = 1;
        }
    }

    /** Numéro de tentative à publier pour l'essai donné de ce message (1, 2 ou 3). */
    public int numeroTentative(int essai) {
        return premierEssai + essai - 1;
    }

    @Override
    public String toString() {
        return "NotificationDemandee[notificationId=" + notificationId + ", compteId=" + compteId
                + ", canal=" + canal + ", premierEssai=" + premierEssai + "]";
    }
}
