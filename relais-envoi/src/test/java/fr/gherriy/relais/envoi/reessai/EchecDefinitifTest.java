package fr.gherriy.relais.envoi.reessai;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.kafka.listener.ListenerExecutionFailedException;
import org.springframework.kafka.support.serializer.DeserializationException;
import org.springframework.mail.MailSendException;

import fr.gherriy.relais.envoi.notification.Canal;
import fr.gherriy.relais.envoi.notification.NotificationDemandee;
import fr.gherriy.relais.envoi.statut.PublicateurStatuts;
import fr.gherriy.relais.envoi.statut.Resultat;
import fr.gherriy.relais.envoi.statut.ResultatTentative;

@ExtendWith({OutputCaptureExtension.class, MockitoExtension.class})
class EchecDefinitifTest {

    private static final String TOPIC = "notifications.demandees";

    @Mock
    private PublicateurStatuts publicateurStatuts;

    private EchecDefinitif echecDefinitif;

    @BeforeEach
    void preparer() {
        ReessaisProperties troisEssais = new ReessaisProperties(3, Duration.ofSeconds(2), 2);
        echecDefinitif = new EchecDefinitif(troisEssais, publicateurStatuts);
    }

    @Test
    void doitSignalerLEchecDefinitifAvecLIdEtLeTypeDErreurSansLAdresse(CapturedOutput sortie) {
        UUID id = UUID.randomUUID();
        NotificationDemandee notification = new NotificationDemandee(id, UUID.randomUUID(), Canal.EMAIL,
                "client@exemple.fr", "Bienvenue", "Merci pour votre inscription.", Instant.now(), 1);
        ConsumerRecord<String, NotificationDemandee> message = new ConsumerRecord<>(TOPIC, 0, 42L, id.toString(), notification);
        Exception erreur = new ListenerExecutionFailedException("Échec du listener",
                new MailSendException("550 <client@exemple.fr> destinataire inconnu"));

        echecDefinitif.accept(message, erreur);

        assertThat(sortie).contains("Échec définitif de l'envoi")
                .contains(id.toString())
                .contains("MailSendException")
                .doesNotContain("client@exemple.fr");
    }

    @Test
    void doitSignalerUnMessageIllisibleSansLeConfondreAvecUnEchecDEnvoi(CapturedOutput sortie) {
        byte[] contenu = "{ce n'est pas du JSON".getBytes(StandardCharsets.UTF_8);
        ConsumerRecord<String, Object> message = new ConsumerRecord<>(TOPIC, 1, 7L, "cle", null);
        Exception erreur = new ListenerExecutionFailedException("Échec du listener",
                new DeserializationException("JSON invalide", contenu, false, new IllegalStateException("analyse")));

        echecDefinitif.accept(message, erreur);

        assertThat(sortie).contains("Message illisible ignoré : partition=1, offset=7")
                .doesNotContain("Échec définitif");
        verifyNoInteractions(publicateurStatuts);
    }

    @Test
    void doitPublierEchecAvecLeDernierNumeroDEssaiEtLeTypeDErreur() {
        UUID id = UUID.randomUUID();
        NotificationDemandee notification = new NotificationDemandee(id, UUID.randomUUID(), Canal.EMAIL,
                "client@exemple.fr", "Bienvenue", "Merci pour votre inscription.", Instant.now(), 1);
        ConsumerRecord<String, NotificationDemandee> message = new ConsumerRecord<>(TOPIC, 0, 42L, id.toString(), notification);
        Exception erreur = new ListenerExecutionFailedException("Échec du listener",
                new MailSendException("SMTP indisponible"));

        echecDefinitif.accept(message, erreur);

        ArgumentCaptor<ResultatTentative> publie = ArgumentCaptor.forClass(ResultatTentative.class);
        verify(publicateurStatuts).publier(publie.capture());
        assertThat(publie.getValue().notificationId()).isEqualTo(id);
        assertThat(publie.getValue().numeroEssai()).isEqualTo(3);
        assertThat(publie.getValue().resultat()).isEqualTo(Resultat.ECHEC);
        assertThat(publie.getValue().erreur()).isEqualTo("MailSendException");
    }

    @Test
    void doitPublierEchecPourUnMessageIllisibleDontLaCleEstUnId() {
        UUID id = UUID.randomUUID();
        byte[] contenu = "{ce n'est pas du JSON".getBytes(StandardCharsets.UTF_8);
        ConsumerRecord<String, Object> message = new ConsumerRecord<>(TOPIC, 1, 8L, id.toString(), null);
        Exception erreur = new ListenerExecutionFailedException("Échec du listener",
                new DeserializationException("JSON invalide", contenu, false, new IllegalStateException("analyse")));

        echecDefinitif.accept(message, erreur);

        ArgumentCaptor<ResultatTentative> publie = ArgumentCaptor.forClass(ResultatTentative.class);
        verify(publicateurStatuts).publier(publie.capture());
        assertThat(publie.getValue().notificationId()).isEqualTo(id);
        assertThat(publie.getValue().numeroEssai()).isEqualTo(1);
        assertThat(publie.getValue().resultat()).isEqualTo(Resultat.ECHEC);
        assertThat(publie.getValue().erreur()).isEqualTo(EchecDefinitif.MESSAGE_ILLISIBLE);
    }

    @Test
    void doitPublierEchecAvecLeDernierNumeroDeLaRelance() {
        UUID id = UUID.randomUUID();
        NotificationDemandee relance = new NotificationDemandee(id, UUID.randomUUID(), Canal.EMAIL,
                "client@exemple.fr", "Bienvenue", "Merci pour votre inscription.", Instant.now(), 4);
        ConsumerRecord<String, NotificationDemandee> message = new ConsumerRecord<>(TOPIC, 0, 43L, id.toString(), relance);
        Exception erreur = new ListenerExecutionFailedException("Échec du listener",
                new MailSendException("SMTP indisponible"));

        echecDefinitif.accept(message, erreur);

        ArgumentCaptor<ResultatTentative> publie = ArgumentCaptor.forClass(ResultatTentative.class);
        verify(publicateurStatuts).publier(publie.capture());
        assertThat(publie.getValue().numeroEssai()).isEqualTo(6);
        assertThat(publie.getValue().resultat()).isEqualTo(Resultat.ECHEC);
    }
}
