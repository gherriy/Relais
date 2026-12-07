package fr.gherriy.relais.envoi.reessai;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.KafkaException;
import org.springframework.kafka.config.ContainerCustomizer;
import org.springframework.kafka.listener.ConcurrentMessageListenerContainer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.ExponentialBackOffWithMaxRetries;

@Configuration
@EnableConfigurationProperties(ReessaisProperties.class)
public class ReessaisConfig {

    /**
     * Remplace le gestionnaire d'erreurs par défaut de Spring Kafka : premier essai, puis réessais avec
     * un délai qui augmente, puis EchecDefinitif.
     */
    @Bean
    DefaultErrorHandler gestionnaireErreurs(ReessaisProperties reessais, EchecDefinitif echecDefinitif,
            EssaiEchoue essaiEchoue) {
        ExponentialBackOffWithMaxRetries delais = new ExponentialBackOffWithMaxRetries(reessais.essais() - 1);
        delais.setInitialInterval(reessais.delaiInitial().toMillis());
        delais.setMultiplier(reessais.multiplicateur());

        DefaultErrorHandler gestionnaire = new DefaultErrorHandler(echecDefinitif, delais);
        gestionnaire.setRetryListeners(essaiEchoue);
        // Les logs internes de Spring Kafka contiennent le message brut de l'exception : on ne les garde qu'en debug.
        gestionnaire.setLogLevel(KafkaException.Level.DEBUG);
        return gestionnaire;
    }

    /**
     * Ajoute le numéro de l'essai (1, 2, 3) dans l'en-tête KafkaHeaders.DELIVERY_ATTEMPT de chaque message reçu.
     */
    @Bean
    ContainerCustomizer<Object, Object, ConcurrentMessageListenerContainer<Object, Object>> numeroEssaiDansLesEnTetes() {
        return conteneur -> conteneur.getContainerProperties().setDeliveryAttemptHeader(true);
    }
}
