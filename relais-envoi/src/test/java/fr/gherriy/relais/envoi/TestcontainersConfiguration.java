package fr.gherriy.relais.envoi;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.utility.DockerImageName;

@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    static final int PORT_SMTP = 1025;
    public static final int PORT_API_MAILPIT = 8025;

    @Bean
    @ServiceConnection
    KafkaContainer kafkaContainer() {
        return new KafkaContainer(DockerImageName.parse("apache/kafka:4.4.0"));
    }

    @Bean
    GenericContainer<?> mailpitContainer() {
        return new GenericContainer<>(DockerImageName.parse("axllent/mailpit:v1.34"))
                .withExposedPorts(PORT_SMTP, PORT_API_MAILPIT);
    }

    @Bean
    DynamicPropertyRegistrar proprietesMailpit(GenericContainer<?> mailpitContainer) {
        return registre -> {
            registre.add("spring.mail.host", mailpitContainer::getHost);
            registre.add("spring.mail.port", () -> mailpitContainer.getMappedPort(PORT_SMTP));
        };
    }
}
