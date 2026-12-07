package fr.gherriy.relais.api.notification;

public class NotificationIntrouvableException extends RuntimeException {

    public NotificationIntrouvableException() {
        super("Notification introuvable");
    }
}
