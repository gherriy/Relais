package fr.gherriy.relais.api.notification.dto;

import java.util.List;

import fr.gherriy.relais.api.notification.NombreParStatut;
import fr.gherriy.relais.api.notification.StatutNotification;

/** Les chiffres affichés en haut de l'écran Envois. Un statut absent du comptage vaut 0. */
public record StatistiquesResponse(long envoyees, long enAttente, long enEchec) {

    public static StatistiquesResponse depuis(List<NombreParStatut> nombres) {
        return new StatistiquesResponse(nombreDe(nombres, StatutNotification.ENVOYEE),
                nombreDe(nombres, StatutNotification.EN_ATTENTE), nombreDe(nombres, StatutNotification.ECHEC));
    }

    private static long nombreDe(List<NombreParStatut> nombres, StatutNotification statut) {
        return nombres.stream()
                .filter(ligne -> ligne.statut() == statut)
                .mapToLong(NombreParStatut::nombre)
                .sum();
    }
}
