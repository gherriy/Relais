package fr.gherriy.relais.api.notification;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import fr.gherriy.relais.api.commun.dto.PageResponse;
import fr.gherriy.relais.api.notification.dto.CleUtiliseeResponse;
import fr.gherriy.relais.api.notification.dto.FiltresNotifications;
import fr.gherriy.relais.api.notification.dto.NotificationAccepteeResponse;
import fr.gherriy.relais.api.notification.dto.NotificationDetailResponse;
import fr.gherriy.relais.api.notification.dto.NotificationResumeResponse;
import fr.gherriy.relais.api.notification.dto.StatistiquesResponse;
import fr.gherriy.relais.api.notification.dto.TentativeResponse;
import fr.gherriy.relais.api.securite.SecurityConfig;

@WebMvcTest(NotificationDashboardController.class)
@Import(SecurityConfig.class)
class NotificationDashboardControllerTest {

    private final UUID compteId = UUID.randomUUID();

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private NotificationService notificationService;

    @Test
    void doitRenvoyerLeDetailAvecLaCleLeContenuEtLHistoriqueDesTentatives() {
        UUID id = UUID.randomUUID();
        Instant maintenant = Instant.parse("2026-12-12T10:00:00Z");
        when(notificationService.detail(compteId, id)).thenReturn(new NotificationDetailResponse(id, Canal.EMAIL,
                "client@exemple.fr", "Bienvenue", "Merci pour votre inscription.", StatutNotification.ENVOYEE,
                maintenant, maintenant, new CleUtiliseeResponse("Site web", "rl_test_abcdef"), List.of(
                        new TentativeResponse(1, StatutTentative.ECHEC, "MailSendException", maintenant),
                        new TentativeResponse(2, StatutTentative.SUCCES, null, maintenant))));

        MvcTestResult resultat = mvc.get().uri("/dashboard/notifications/{id}", id).with(connecte()).exchange();

        assertThat(resultat).hasStatus(HttpStatus.OK);
        assertThat(resultat).bodyJson().extractingPath("$.statut").isEqualTo("ENVOYEE");
        assertThat(resultat).bodyJson().extractingPath("$.destinataire").isEqualTo("client@exemple.fr");
        assertThat(resultat).bodyJson().extractingPath("$.contenu").isEqualTo("Merci pour votre inscription.");
        assertThat(resultat).bodyJson().extractingPath("$.cle.nom").isEqualTo("Site web");
        assertThat(resultat).bodyJson().extractingPath("$.cle.prefixe").isEqualTo("rl_test_abcdef");
        assertThat(resultat).bodyJson().doesNotHavePath("$.cle.hash");
        assertThat(resultat).bodyJson().extractingPath("$.tentatives[0].numero").isEqualTo(1);
        assertThat(resultat).bodyJson().extractingPath("$.tentatives[0].erreur").isEqualTo("MailSendException");
        assertThat(resultat).bodyJson().extractingPath("$.tentatives[1].statut").isEqualTo("SUCCES");
    }

    @Test
    void doitRenvoyer404QuandLaNotificationEstIntrouvable() {
        UUID id = UUID.randomUUID();
        when(notificationService.detail(compteId, id)).thenThrow(new NotificationIntrouvableException());

        MvcTestResult resultat = mvc.get().uri("/dashboard/notifications/{id}", id).with(connecte()).exchange();

        assertThat(resultat).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(resultat).bodyJson().extractingPath("$.title").isEqualTo("Notification introuvable");
    }

    @Test
    void doitRefuserLeDetailSansJeton() {
        assertThat(mvc.get().uri("/dashboard/notifications/{id}", UUID.randomUUID())).hasStatus(HttpStatus.UNAUTHORIZED);
        verifyNoInteractions(notificationService);
    }

    @Test
    void doitListerLesEnvoisAvecLesFiltresDeLUrl() {
        UUID id = UUID.randomUUID();
        Instant maintenant = Instant.parse("2026-12-12T10:00:00Z");
        FiltresNotifications filtres = new FiltresNotifications(StatutNotification.ECHEC, null, "client");
        when(notificationService.lister(eq(compteId), eq(filtres), any(Pageable.class))).thenReturn(new PageResponse<>(
                List.of(new NotificationResumeResponse(id, Canal.EMAIL, "client@exemple.fr", "Bienvenue",
                        StatutNotification.ECHEC, maintenant, maintenant)), 0, 20, 1, 1));

        MvcTestResult resultat = mvc.get().uri("/dashboard/notifications?statut=ECHEC&destinataire=client")
                .with(connecte()).exchange();

        assertThat(resultat).hasStatus(HttpStatus.OK);
        assertThat(resultat).bodyJson().extractingPath("$.contenu[0].id").isEqualTo(id.toString());
        assertThat(resultat).bodyJson().extractingPath("$.contenu[0].statut").isEqualTo("ECHEC");
        assertThat(resultat).bodyJson().extractingPath("$.totalElements").isEqualTo(1);
    }

    @Test
    void doitRefuserUnStatutInconnu() {
        MvcTestResult resultat = mvc.get().uri("/dashboard/notifications?statut=PERDU").with(connecte()).exchange();

        assertThat(resultat).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(resultat).bodyJson().extractingPath("$.erreurs.statut").isEqualTo("Valeur invalide");
        verifyNoInteractions(notificationService);
    }

    @Test
    void doitRefuserLaListeSansJeton() {
        assertThat(mvc.get().uri("/dashboard/notifications")).hasStatus(HttpStatus.UNAUTHORIZED);
        verifyNoInteractions(notificationService);
    }

    @Test
    void doitRenvoyerLesChiffresDepuisLInstantDemande() {
        Instant minuit = Instant.parse("2026-12-24T23:00:00Z");
        when(notificationService.statistiques(compteId, minuit)).thenReturn(new StatistiquesResponse(12, 3, 2));

        MvcTestResult resultat = mvc.get().uri("/dashboard/notifications/statistiques?depuis=2026-12-24T23:00:00Z")
                .with(connecte()).exchange();

        assertThat(resultat).hasStatus(HttpStatus.OK);
        assertThat(resultat).bodyJson().extractingPath("$.envoyees").isEqualTo(12);
        assertThat(resultat).bodyJson().extractingPath("$.enAttente").isEqualTo(3);
        assertThat(resultat).bodyJson().extractingPath("$.enEchec").isEqualTo(2);
    }

    @Test
    void doitRefuserLesChiffresSansDateDeDepart() {
        MvcTestResult resultat = mvc.get().uri("/dashboard/notifications/statistiques").with(connecte()).exchange();

        assertThat(resultat).hasStatus(HttpStatus.BAD_REQUEST);
        verifyNoInteractions(notificationService);
    }

    @Test
    void doitRefuserUneDateDeDepartInvalide() {
        MvcTestResult resultat = mvc.get().uri("/dashboard/notifications/statistiques?depuis=hier")
                .with(connecte()).exchange();

        assertThat(resultat).hasStatus(HttpStatus.BAD_REQUEST);
        verifyNoInteractions(notificationService);
    }

    @Test
    void doitRefuserLesChiffresSansJeton() {
        assertThat(mvc.get().uri("/dashboard/notifications/statistiques?depuis=2026-12-24T23:00:00Z"))
                .hasStatus(HttpStatus.UNAUTHORIZED);
        verifyNoInteractions(notificationService);
    }

    @Test
    void doitAccepterLaRelanceDUnEnvoiEnEchec() {
        UUID id = UUID.randomUUID();
        when(notificationService.relancer(compteId, id))
                .thenReturn(new NotificationAccepteeResponse(id, StatutNotification.EN_ATTENTE));

        MvcTestResult resultat = mvc.post().uri("/dashboard/notifications/{id}/relance", id).with(connecte())
                .exchange();

        assertThat(resultat).hasStatus(HttpStatus.ACCEPTED);
        assertThat(resultat).bodyJson().extractingPath("$.id").isEqualTo(id.toString());
        assertThat(resultat).bodyJson().extractingPath("$.statut").isEqualTo("EN_ATTENTE");
    }

    @Test
    void doitRenvoyer404QuandOnRelanceLEnvoiDUnAutreCompte() {
        UUID id = UUID.randomUUID();
        when(notificationService.relancer(compteId, id)).thenThrow(new NotificationIntrouvableException());

        MvcTestResult resultat = mvc.post().uri("/dashboard/notifications/{id}/relance", id).with(connecte())
                .exchange();

        assertThat(resultat).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(resultat).bodyJson().extractingPath("$.title").isEqualTo("Notification introuvable");
    }

    @Test
    void doitRenvoyer409QuandOnRelanceUnEnvoiQuiNEstPasEnEchec() {
        UUID id = UUID.randomUUID();
        when(notificationService.relancer(compteId, id)).thenThrow(new NotificationPasEnEchecException());

        MvcTestResult resultat = mvc.post().uri("/dashboard/notifications/{id}/relance", id).with(connecte())
                .exchange();

        assertThat(resultat).hasStatus(HttpStatus.CONFLICT);
        assertThat(resultat).bodyJson().extractingPath("$.title").isEqualTo("Relance impossible");
        assertThat(resultat).bodyJson().extractingPath("$.detail")
                .isEqualTo("Seul un envoi en échec peut être relancé");
    }

    @Test
    void doitRefuserLaRelanceSansJeton() {
        assertThat(mvc.post().uri("/dashboard/notifications/{id}/relance", UUID.randomUUID()))
                .hasStatus(HttpStatus.UNAUTHORIZED);
        verifyNoInteractions(notificationService);
    }

    private RequestPostProcessor connecte() {
        return jwt().jwt(jeton -> jeton.subject(compteId.toString()));
    }
}
