package fr.gherriy.relais.api.notification;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import fr.gherriy.relais.api.TestcontainersConfiguration;
import fr.gherriy.relais.api.cleapi.CleApi;
import fr.gherriy.relais.api.cleapi.Environnement;
import fr.gherriy.relais.api.compte.Compte;
import fr.gherriy.relais.api.notification.dto.FiltresNotifications;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;

@SpringBootTest(properties = {
        "spring.jpa.properties.hibernate.generate_statistics=true",
        "logging.level.org.hibernate.engine.internal.StatisticalLoggingSessionEventListener=WARN" })
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
@Transactional
class NotificationRepositoryIntegrationTest {

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    private Statistics statistiques;

    @BeforeEach
    void preparer() {
        statistiques = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
    }

    @Test
    void doitChargerLaNotificationSaCleEtSesTentativesTrieesEnUneSeuleRequete() {
        Notification notification = enregistrerNotificationAvecTentatives(3);
        statistiques.clear();

        Notification detail = notificationRepository
                .findDetailByIdAndCompteId(notification.getId(), notification.getCompte().getId())
                .orElseThrow();
        List<Integer> numeros = detail.getTentatives().stream().map(tentative -> (int) tentative.getNumero()).toList();
        String nomCle = detail.getCleApi().getNom();

        assertThat(numeros).containsExactly(1, 2, 3);
        assertThat(nomCle).isEqualTo("Site web");
        assertThat(statistiques.getPrepareStatementCount()).isEqualTo(1);
    }

    @Test
    void doitTrouverUneNotificationQuiNAEncoreAucuneTentative() {
        Notification notification = enregistrerNotificationAvecTentatives(0);

        assertThat(notificationRepository.findDetailByIdAndCompteId(notification.getId(), notification.getCompte().getId()))
                .hasValueSatisfying(detail -> assertThat(detail.getTentatives()).isEmpty());
    }

    @Test
    void neDoitPasTrouverLaNotificationDUnAutreCompte() {
        Notification notification = enregistrerNotificationAvecTentatives(1);

        assertThat(notificationRepository.findDetailByIdAndCompteId(notification.getId(), UUID.randomUUID())).isEmpty();
    }

        @Test
    void doitListerSeulementLesNotificationsDuCompteAvecLeStatutDemande() {
        CleApi cle = enregistrerCle();
        enregistrerNotification(cle, "a@exemple.fr", false);
        Notification envoyee = enregistrerNotification(cle, "b@exemple.fr", true);
        enregistrerNotification(enregistrerCle(), "c@exemple.fr", true); // autre compte
        viderLeCache();

        Page<Notification> page = lister(cle, new FiltresNotifications(StatutNotification.ENVOYEE, Canal.EMAIL, null));

        assertThat(page.getContent()).extracting(Notification::getId).containsExactly(envoyee.getId());
    }

    @Test
    void doitChercherLeDestinataireSansTenirCompteDesMajuscules() {
        CleApi cle = enregistrerCle();
        Notification client = enregistrerNotification(cle, "Client@Exemple.fr", false);
        enregistrerNotification(cle, "autre@exemple.fr", false);
        viderLeCache();

        Page<Notification> page = lister(cle, new FiltresNotifications(null, null, "client"));

        assertThat(page.getContent()).extracting(Notification::getId).containsExactly(client.getId());
    }

    @Test
    void doitChercherLesJokersSqlCommeDesCaracteresOrdinaires() {
        CleApi cle = enregistrerCle();
        Notification avecTiret = enregistrerNotification(cle, "a_b@exemple.fr", false);
        enregistrerNotification(cle, "axb@exemple.fr", false); // trouvée à tort si _ restait un joker
        viderLeCache();

        Page<Notification> page = lister(cle, new FiltresNotifications(null, null, "a_b"));

        assertThat(page.getContent()).extracting(Notification::getId).containsExactly(avecTiret.getId());
    }

    @Test
    void doitListerUnePageEnUneSeuleRequeteSansChargerLesRelations() {
        CleApi cle = enregistrerCle();
        enregistrerNotification(cle, "a@exemple.fr", false);
        enregistrerNotification(cle, "b@exemple.fr", true);
        viderLeCache();
        statistiques.clear();

        Page<Notification> page = lister(cle, new FiltresNotifications(null, null, null));
        page.getContent().forEach(notification -> notification.getDestinataire());

        assertThat(page.getContent()).hasSize(2);
        assertThat(statistiques.getPrepareStatementCount()).isEqualTo(1);
    }

    @Test
    void doitCompterParStatutSeulementLesEnvoisDuCompte() {
        CleApi cle = enregistrerCle();
        enregistrerNotification(cle, "a@exemple.fr", true);
        enregistrerNotification(cle, "b@exemple.fr", true);
        enregistrerNotification(cle, "c@exemple.fr", false);
        enregistrerNotification(enregistrerCle(), "d@exemple.fr", true); // autre compte
        viderLeCache();

        List<NombreParStatut> nombres = notificationRepository.compterParStatut(cle.getCompte().getId(),
                Instant.now().minus(1, ChronoUnit.HOURS));

        assertThat(nombres).containsExactlyInAnyOrder(new NombreParStatut(StatutNotification.ENVOYEE, 2),
                new NombreParStatut(StatutNotification.EN_ATTENTE, 1));
    }

    @Test
    void neDoitPasCompterLesEnvoisCreesAvantLaDateDeDepart() {
        CleApi cle = enregistrerCle();
        enregistrerNotification(cle, "a@exemple.fr", true);
        viderLeCache();

        assertThat(notificationRepository.compterParStatut(cle.getCompte().getId(),
                Instant.now().plus(1, ChronoUnit.HOURS))).isEmpty();
    }

    /** Enregistre un compte, une clé, une notification et ses tentatives, puis vide le cache d'Hibernate. */
    private Notification enregistrerNotificationAvecTentatives(int nombre) {
        Compte compte = new Compte("Projet test", "dev-" + UUID.randomUUID() + "@exemple.fr", "hash-bcrypt");
        CleApi cle = new CleApi(compte, "Site web", Environnement.TEST, "rl_test_abcdef", UUID.randomUUID().toString());
        Notification notification = new Notification(compte, cle, Canal.EMAIL, "client@exemple.fr",
                "Bienvenue", "Merci pour votre inscription.");
        entityManager.persist(compte);
        entityManager.persist(cle);
        entityManager.persist(notification);
        // Insérées dans le désordre (3, 2, 1) pour vérifier que @OrderBy trie bien par numéro.
        for (int numero = nombre; numero >= 1; numero--) {
            StatutTentative statut = numero == nombre ? StatutTentative.SUCCES : StatutTentative.ECHEC;
            entityManager.persist(new Tentative(notification, numero, statut, null, Instant.now()));
        }
        entityManager.flush();
        entityManager.clear();
        return notification;
    }

    private Page<Notification> lister(CleApi cle, FiltresNotifications filtres) {
        return notificationRepository.findAll(
                NotificationSpecifications.correspondant(cle.getCompte().getId(), filtres), PageRequest.of(0, 20));
    }

    private CleApi enregistrerCle() {
        Compte compte = new Compte("Projet test", "dev-" + UUID.randomUUID() + "@exemple.fr", "hash-bcrypt");
        CleApi cle = new CleApi(compte, "Site web", Environnement.TEST, "rl_test_abcdef", UUID.randomUUID().toString());
        entityManager.persist(compte);
        entityManager.persist(cle);
        return cle;
    }

    private Notification enregistrerNotification(CleApi cle, String destinataire, boolean envoyee) {
        Notification notification = new Notification(cle.getCompte(), cle, Canal.EMAIL, destinataire,
                "Bienvenue", "Merci pour votre inscription.");
        if (envoyee) {
            notification.marquerEnvoyee();
        }
        entityManager.persist(notification);
        return notification;
    }

    private void viderLeCache() {
        entityManager.flush();
        entityManager.clear();
    }
}
