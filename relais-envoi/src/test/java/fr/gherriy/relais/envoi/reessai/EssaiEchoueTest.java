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
import org.springframework.kafka.listener.ListenerExecutionFailedException;
import org.springframework.kafka.support.serializer.DeserializationException;
import org.springframework.mail.MailSendException;

import fr.gherriy.relais.envoi.notification.Canal;
import fr.gherriy.relais.envoi.notification.NotificationDemandee;
import fr.gherriy.relais.envoi.statut.PublicateurStatuts;
import fr.gherriy.relais.envoi.statut.Resultat;
import fr.gherriy.relais.envoi.statut.ResultatTentative;

@ExtendWith(MockitoExtension.class)
class EssaiEchoueTest {

    private static final String TOPIC = "notifications.demandees";

    @Mock
    private PublicateurStatuts publicateurStatuts;

    private EssaiEchoue essaiEchoue;

    private final UUID id = UUID.randomUUID();
    private final ConsumerRecord<String, NotificationDemandee> message = new ConsumerRecord<>(TOPIC, 0, 0L,
            id.toString(), new NotificationDemandee(id, UUID.randomUUID(), Canal.EMAIL, "client@exemple.fr",
                    "Bienvenue", "Merci pour votre inscription.", Instant.now(), 1));
    private final Exception erreurSmtp = new ListenerExecutionFailedException("Échec du listener",
            new MailSendException("SMTP indisponible"));

    @BeforeEach
    void preparer() {
        ReessaisProperties troisEssais = new ReessaisProperties(3, Duration.ofSeconds(2), 2);
        essaiEchoue = new EssaiEchoue(troisEssais, publicateurStatuts);
    }

    @Test
    void doitPublierNouvelEssaiQuandUnAutreEssaiVaSuivre() {
        essaiEchoue.failedDelivery(message, erreurSmtp, 2);

        ArgumentCaptor<ResultatTentative> publie = ArgumentCaptor.forClass(ResultatTentative.class);
        verify(publicateurStatuts).publier(publie.capture());
        assertThat(publie.getValue().notificationId()).isEqualTo(id);
        assertThat(publie.getValue().numeroEssai()).isEqualTo(2);
        assertThat(publie.getValue().resultat()).isEqualTo(Resultat.NOUVEL_ESSAI);
        assertThat(publie.getValue().erreur()).isEqualTo("MailSendException");
    }

    @Test
    void doitNePasPublierNouvelEssaiApresLeDernierEssai() {
        essaiEchoue.failedDelivery(message, erreurSmtp, 3);

        verifyNoInteractions(publicateurStatuts);
    }

    @Test
    void doitIgnorerUnMessageIllisible() {
        byte[] contenu = "{ce n'est pas du JSON".getBytes(StandardCharsets.UTF_8);
        ConsumerRecord<String, Object> illisible = new ConsumerRecord<>(TOPIC, 1, 7L, "cle", null);
        Exception erreur = new ListenerExecutionFailedException("Échec du listener",
                new DeserializationException("JSON invalide", contenu, false, new IllegalStateException("analyse")));

        essaiEchoue.failedDelivery(illisible, erreur, 1);

        verifyNoInteractions(publicateurStatuts);
    }

    @Test
    void doitPublierNouvelEssaiAvecLeNumeroDeLaRelance() {
        ConsumerRecord<String, NotificationDemandee> relance = new ConsumerRecord<>(TOPIC, 0, 1L, id.toString(),
                new NotificationDemandee(id, UUID.randomUUID(), Canal.EMAIL, "client@exemple.fr", "Bienvenue",
                        "Merci pour votre inscription.", Instant.now(), 4));

        essaiEchoue.failedDelivery(relance, erreurSmtp, 1);

        ArgumentCaptor<ResultatTentative> publie = ArgumentCaptor.forClass(ResultatTentative.class);
        verify(publicateurStatuts).publier(publie.capture());
        assertThat(publie.getValue().numeroEssai()).isEqualTo(4);
        assertThat(publie.getValue().resultat()).isEqualTo(Resultat.NOUVEL_ESSAI);
    }
}
