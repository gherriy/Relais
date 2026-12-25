package fr.gherriy.relais.api.notification;

/** Une ligne du comptage des envois : un statut et le nombre de notifications qui l'ont. */
public record NombreParStatut(StatutNotification statut, long nombre) {
}
