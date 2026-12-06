package fr.gherriy.relais.envoi.email;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

import fr.gherriy.relais.envoi.notification.NotificationDemandee;

@Component
public class EnvoyeurEmail {

    private static final Logger log = LoggerFactory.getLogger(EnvoyeurEmail.class);

    private final JavaMailSender mailSender;
    private final String expediteur;

    public EnvoyeurEmail(JavaMailSender mailSender, @Value("${relais.envoi.expediteur}") String expediteur) {
        this.mailSender = mailSender;
        this.expediteur = expediteur;
    }

    public void envoyer(NotificationDemandee notification) {
        SimpleMailMessage email = new SimpleMailMessage();
        email.setFrom(expediteur);
        email.setTo(notification.destinataire());
        email.setSubject(notification.sujet());
        email.setText(notification.contenu());

        long debut = System.nanoTime();
        mailSender.send(email);
        log.info("Email envoyé : notificationId={}, dureeMs={}", notification.notificationId(),
                (System.nanoTime() - debut) / 1_000_000);
    }
}
