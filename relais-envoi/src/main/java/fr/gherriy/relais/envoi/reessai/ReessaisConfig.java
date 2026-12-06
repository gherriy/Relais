package fr.gherriy.relais.envoi.reessai;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.kafka.KafkaException;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.ExponentialBackOffWithMaxRetries;

@Configuration
@EnableConfigurationProperties(ReessaisProperties.class)
public class ReessaisConfig {

    private static final Logger log = LoggerFactory.getLogger(ReessaisConfig.class);

    /**
     * Remplace le gestionnaire d'erreurs par défaut de Spring Kafka : premier essai, puis réessais avec
     * un délai qui augmente, puis EchecDefinitif.
     */
    @Bean
    DefaultErrorHandler gestionnaireErreurs(ReessaisProperties reessais, EchecDefinitif echecDefinitif) {
        ExponentialBackOffWithMaxRetries delais = new ExponentialBackOffWithMaxRetries(reessais.essais() - 1);
        delais.setInitialInterval(reessais.delaiInitial().toMillis());
        delais.setMultiplier(reessais.multiplicateur());

        DefaultErrorHandler gestionnaire = new DefaultErrorHandler(echecDefinitif, delais);
        gestionnaire.setRetryListeners(ReessaisConfig::tracerEssaiEchoue);
        // Les logs internes de Spring Kafka contiennent le message brut de l'exception : on ne les garde qu'en debug.
        gestionnaire.setLogLevel(KafkaException.Level.DEBUG);
        return gestionnaire;
    }

    private static void tracerEssaiEchoue(ConsumerRecord<?, ?> message, Exception erreur, int essai) {
        if (EchecDefinitif.estIllisible(erreur)) {
            return; // jamais réessayé : EchecDefinitif le signale comme message illisible
        }
        log.warn("Essai {} échoué : notificationId={}, erreur={}", essai, message.key(),
                NestedExceptionUtils.getMostSpecificCause(erreur).getClass().getSimpleName());
    }
}
