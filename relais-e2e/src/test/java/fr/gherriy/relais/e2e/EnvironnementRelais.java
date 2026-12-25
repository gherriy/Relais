package fr.gherriy.relais.e2e;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.stream.Stream;

import org.slf4j.LoggerFactory;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.Network;
import org.testcontainers.containers.output.Slf4jLogConsumer;
import org.testcontainers.containers.wait.strategy.WaitStrategy;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.images.builder.ImageFromDockerfile;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.lifecycle.Startables;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Relais complet dans Docker, démarré une seule fois pour tous les tests : PostgreSQL, Kafka et Mailpit, puis
 * relais-api et relais-envoi lancés depuis leurs jars, comme en production. Les conteneurs se parlent sur un
 * réseau Docker privé par leur nom (postgres, kafka, mailpit) ; les tests ne passent que par l'API HTTP de Relais
 * et de Mailpit.
 */
final class EnvironnementRelais {

    private static final String SECRET_JWT = "secret-de-test-uniquement-pour-les-tests-automatiques";
    private static final String KAFKA_DANS_LE_RESEAU = "kafka:19092";
    private static final int PORT_SMTP = 1025;
    private static final int PORT_API_MAILPIT = 8025;
    private static final int PORT_RELAIS_API = 8080;
    private static final int PORT_RELAIS_ENVOI = 8081;

    private static final Network RESEAU = Network.newNetwork();

    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(DockerImageName.parse("postgres:18"))
            .withDatabaseName("relais")
            .withUsername("relais")
            .withPassword("relais")
            .withNetwork(RESEAU)
            .withNetworkAliases("postgres");

    private static final KafkaContainer KAFKA = new KafkaContainer(DockerImageName.parse("apache/kafka:4.4.0"))
            .withNetwork(RESEAU)
            .withListener(KAFKA_DANS_LE_RESEAU);

    // Le mode « chaos » de Mailpit fait échouer les envois SMTP à la demande (voir le test d'échec).
    private static final GenericContainer<?> MAILPIT = new GenericContainer<>(
            DockerImageName.parse("axllent/mailpit:v1.34"))
            .withEnv("MP_ENABLE_CHAOS", "true")
            .withExposedPorts(PORT_SMTP, PORT_API_MAILPIT)
            .withNetwork(RESEAU)
            .withNetworkAliases("mailpit");

    private static final GenericContainer<?> RELAIS_API = new GenericContainer<>(imageDepuisLeJar("relais-api"))
            .withEnv("SPRING_PROFILES_ACTIVE", "docker")
            .withEnv("SPRING_DATASOURCE_URL", "jdbc:postgresql://postgres:5432/relais")
            .withEnv("SPRING_DATASOURCE_USERNAME", "relais")
            .withEnv("SPRING_DATASOURCE_PASSWORD", "relais")
            .withEnv("SPRING_KAFKA_BOOTSTRAP_SERVERS", KAFKA_DANS_LE_RESEAU)
            .withEnv("RELAIS_JWT_SECRET", SECRET_JWT)
            .withExposedPorts(PORT_RELAIS_API)
            .withNetwork(RESEAU)
            .dependsOn(POSTGRES, KAFKA)
            .waitingFor(enBonneSante(PORT_RELAIS_API))
            .withLogConsumer(new Slf4jLogConsumer(LoggerFactory.getLogger("relais-api")));

    private static final GenericContainer<?> RELAIS_ENVOI = new GenericContainer<>(imageDepuisLeJar("relais-envoi"))
            .withEnv("SPRING_PROFILES_ACTIVE", "docker")
            .withEnv("SPRING_KAFKA_BOOTSTRAP_SERVERS", KAFKA_DANS_LE_RESEAU)
            .withEnv("SPRING_MAIL_HOST", "mailpit")
            .withEnv("SPRING_MAIL_PORT", String.valueOf(PORT_SMTP))
            .withExposedPorts(PORT_RELAIS_ENVOI)
            .withNetwork(RESEAU)
            .dependsOn(KAFKA, MAILPIT)
            .waitingFor(enBonneSante(PORT_RELAIS_ENVOI))
            .withLogConsumer(new Slf4jLogConsumer(LoggerFactory.getLogger("relais-envoi")));

    static {
        // Démarre chaque service après ses dépendances (dependsOn). Testcontainers arrête tout à la fin des tests.
        Startables.deepStart(RELAIS_API, RELAIS_ENVOI).join();
    }

    private EnvironnementRelais() {
    }

    static String urlRelaisApi() {
        return "http://" + RELAIS_API.getHost() + ":" + RELAIS_API.getMappedPort(PORT_RELAIS_API);
    }

    static String urlMailpit() {
        return "http://" + MAILPIT.getHost() + ":" + MAILPIT.getMappedPort(PORT_API_MAILPIT);
    }

    /**
     * Image Docker construite à partir du jar produit par Maven (phase package du module). Elle est créée pour les
     * tests puis supprimée : le dépôt n'a pas besoin de Dockerfile pour ces tests.
     */
    private static ImageFromDockerfile imageDepuisLeJar(String module) {
        return new ImageFromDockerfile("relais-e2e-" + module, true)
                .withFileFromPath("app.jar", jarDuModule(module))
                .withDockerfileFromBuilder(dockerfile -> dockerfile
                        .from("eclipse-temurin:25-jre")
                        .copy("app.jar", "/app/app.jar")
                        .entryPoint("java", "-jar", "/app/app.jar")
                        .build());
    }

    private static Path jarDuModule(String module) {
        Path cible = Path.of("..", module, "target").toAbsolutePath().normalize();
        String aide = "Jar de " + module + " introuvable dans " + cible
                + " : lancez ./mvnw verify depuis la racine du projet (ou ./mvnw package -DskipTests avant ces tests)";
        try (Stream<Path> fichiers = Files.list(cible)) {
            return fichiers.filter(fichier -> fichier.getFileName().toString().endsWith(".jar"))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException(aide));
        } catch (IOException exception) {
            throw new IllegalStateException(aide, exception);
        }
    }

    /** Le service est prêt quand Spring Boot a fini de démarrer et que /actuator/health répond 200. */
    private static WaitStrategy enBonneSante(int port) {
        return Wait.forHttp("/actuator/health")
                .forPort(port)
                .forStatusCode(200)
                .withStartupTimeout(Duration.ofMinutes(2));
    }
}
