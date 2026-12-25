package fr.gherriy.relais.envoi.notification;

import static fr.gherriy.relais.envoi.notification.EcouteurNotifications.TOPIC_NOTIFICATIONS_DEMANDEES;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/**
 * Déclare le topic lu par relais-envoi, avec les mêmes réglages que relais-api. Sans cette déclaration, si
 * relais-envoi démarre en premier, Kafka crée le topic avec une seule partition au moment de l'abonnement ;
 * relais-api le passe ensuite à 3 partitions, mais le consommateur ne voit les nouvelles qu'au bout de plusieurs
 * minutes et les messages qui y arrivent attendent.
 */
@Configuration
public class NotificationKafkaConfig {

    @Bean
    NewTopic topicNotificationsDemandees() {
        return TopicBuilder.name(TOPIC_NOTIFICATIONS_DEMANDEES)
                .partitions(3)
                .replicas(1)
                .build();
    }
}
