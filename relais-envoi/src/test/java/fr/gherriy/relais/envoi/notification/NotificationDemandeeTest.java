package fr.gherriy.relais.envoi.notification;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.springframework.kafka.support.serializer.JacksonJsonDeserializer;

class NotificationDemandeeTest {

    private static final String TOPIC = "notifications.demandees";

    @Test
    void doitNumeroterAPartirDe1UnMessagePublieAvantLesRelances() {
        // Un message resté dans Kafka depuis une version précédente : il n'a pas de champ premierEssai.
        String ancienMessage = """
                {"notificationId":"6f1c2a52-8e3b-4c1e-9a3f-2b7d4c5e6f70",
                 "compteId":"0b2d3e4f-5a6b-4c7d-8e9f-a0b1c2d3e4f5","canal":"EMAIL",
                 "destinataire":"client@exemple.fr","sujet":"Bienvenue","contenu":"Bonjour",
                 "creeLe":"2026-12-29T09:00:00Z"}
                """;

        try (JacksonJsonDeserializer<NotificationDemandee> deserialiseur =
                new JacksonJsonDeserializer<>(NotificationDemandee.class)) {
            NotificationDemandee lu = deserialiseur.deserialize(TOPIC, ancienMessage.getBytes(StandardCharsets.UTF_8));

            assertThat(lu.premierEssai()).isEqualTo(1);
            assertThat(lu.numeroTentative(3)).isEqualTo(3);
        }
    }
}
