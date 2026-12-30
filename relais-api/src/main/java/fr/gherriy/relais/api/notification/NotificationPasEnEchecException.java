package fr.gherriy.relais.api.notification;

/** Levée quand on relance un envoi qui n'est pas en échec (déjà envoyé, ou déjà en attente). */
public class NotificationPasEnEchecException extends RuntimeException {

    public NotificationPasEnEchecException() {
        super("Seul un envoi en échec peut être relancé");
    }
}
