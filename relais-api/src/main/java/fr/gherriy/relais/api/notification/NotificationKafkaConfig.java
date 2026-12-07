package fr.gherriy.relais.api.notification;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class NotificationKafkaConfig {

    public static final String TOPIC_NOTIFICATIONS_DEMANDEES = "notifications.demandees";
    public static final String TOPIC_NOTIFICATIONS_STATUTS = "notifications.statuts";

    @Bean
    NewTopic topicNotificationsDemandees() {
        return TopicBuilder.name(TOPIC_NOTIFICATIONS_DEMANDEES)
                .partitions(3)
                .replicas(1)
                .build();
    }

    /** Aussi déclaré par relais-envoi : relais-api peut ainsi démarrer en premier sans attendre que le topic existe. */
    @Bean
    NewTopic topicNotificationsStatuts() {
        return TopicBuilder.name(TOPIC_NOTIFICATIONS_STATUTS)
                .partitions(3)
                .replicas(1)
                .build();
    }
}
