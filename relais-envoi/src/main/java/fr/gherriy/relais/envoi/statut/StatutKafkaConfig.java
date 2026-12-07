package fr.gherriy.relais.envoi.statut;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class StatutKafkaConfig {

    public static final String TOPIC_NOTIFICATIONS_STATUTS = "notifications.statuts";

    @Bean
    NewTopic topicNotificationsStatuts() {
        return TopicBuilder.name(TOPIC_NOTIFICATIONS_STATUTS)
                .partitions(3)
                .replicas(1)
                .build();
    }
}
