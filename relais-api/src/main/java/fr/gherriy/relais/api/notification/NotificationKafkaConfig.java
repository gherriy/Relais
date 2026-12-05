package fr.gherriy.relais.api.notification;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class NotificationKafkaConfig {

    public static final String TOPIC_NOTIFICATIONS_DEMANDEES = "notifications.demandees";

    @Bean
    NewTopic topicNotificationsDemandees() {
        return TopicBuilder.name(TOPIC_NOTIFICATIONS_DEMANDEES)
                .partitions(3)
                .replicas(1)
                .build();
    }
}
