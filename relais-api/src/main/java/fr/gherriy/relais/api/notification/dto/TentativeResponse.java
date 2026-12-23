package fr.gherriy.relais.api.notification.dto;

import java.time.Instant;

import fr.gherriy.relais.api.notification.StatutTentative;
import fr.gherriy.relais.api.notification.Tentative;

/** Une tentative d'envoi, dans le détail d'une notification. */
public record TentativeResponse(int numero, StatutTentative statut, String erreur, Instant tenteeLe) {

    public static TentativeResponse depuis(Tentative tentative) {
        return new TentativeResponse(tentative.getNumero(), tentative.getStatut(), tentative.getMessageErreur(),
                tentative.getTenteeLe());
    }
}
