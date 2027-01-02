package fr.gherriy.relais.api.notification;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import fr.gherriy.relais.api.cleapi.AuthentificationCleApiService;
import fr.gherriy.relais.api.cleapi.CleApiAuthentifiee;
import fr.gherriy.relais.api.cleapi.Environnement;
import fr.gherriy.relais.api.modele.VariablesManquantesException;
import fr.gherriy.relais.api.notification.dto.NotificationAccepteeResponse;
import fr.gherriy.relais.api.notification.dto.NotificationResponse;
import fr.gherriy.relais.api.securite.PointEntreeCleApi;
import fr.gherriy.relais.api.securite.SecuriteCleApiConfig;
import fr.gherriy.relais.api.securite.SecurityConfig;

@WebMvcTest(NotificationController.class)
@Import({ SecurityConfig.class, SecuriteCleApiConfig.class, PointEntreeCleApi.class })
class NotificationControllerTest {

    private static final String CLE = "rl_test_secret";

    private final CleApiAuthentifiee application =
            new CleApiAuthentifiee(UUID.randomUUID(), UUID.randomUUID(), Environnement.TEST);

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private NotificationService notificationService;

    @MockitoBean
    private AuthentificationCleApiService authentificationCleApiService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @BeforeEach
    void preparer() {
        when(authentificationCleApiService.authentifier(CLE)).thenReturn(Optional.of(application));
    }

    @Test
    void doitAccepterLaNotificationAvecUn202EtRenvoyerSonIdEtSonStatut() {
        UUID id = UUID.randomUUID();
        when(notificationService.creer(eq(application), any()))
                .thenReturn(new NotificationAccepteeResponse(id, StatutNotification.EN_ATTENTE));

        MvcTestResult resultat = envoyer("""
                {"canal": "EMAIL", "destinataire": "client@exemple.fr",
                 "sujet": "Bienvenue", "contenu": "Merci pour votre inscription."}
                """);

        assertThat(resultat).hasStatus(HttpStatus.ACCEPTED);
        assertThat(resultat).bodyJson().extractingPath("$.id").isEqualTo(id.toString());
        assertThat(resultat).bodyJson().extractingPath("$.statut").isEqualTo("EN_ATTENTE");
    }

    @Test
    void doitRefuserUnDestinataireQuiNEstPasUnEmail() {
        MvcTestResult resultat = envoyer("""
                {"canal": "EMAIL", "destinataire": "pas-un-email",
                 "sujet": "Bienvenue", "contenu": "Merci."}
                """);

        assertThat(resultat).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(resultat).bodyJson().extractingPath("$.erreurs.destinataire")
                .isEqualTo("Le destinataire doit être une adresse email valide");
        verifyNoInteractions(notificationService);
    }

    @Test
    void doitSignalerChaqueChampManquant() {
        MvcTestResult resultat = envoyer("""
                {"destinataire": "client@exemple.fr"}
                """);

        assertThat(resultat).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(resultat).bodyJson().extractingPath("$.erreurs.canal").isEqualTo("Le canal est obligatoire (EMAIL)");
        assertThat(resultat).bodyJson().extractingPath("$.erreurs.sujet").isEqualTo("Le sujet est obligatoire");
        assertThat(resultat).bodyJson().extractingPath("$.erreurs.contenu").isEqualTo("Le contenu est obligatoire");
        verifyNoInteractions(notificationService);
    }

    @Test
    void doitAccepterUnModeleEtSesVariablesSansSujetNiContenu() {
        when(notificationService.creer(eq(application), any()))
                .thenReturn(new NotificationAccepteeResponse(UUID.randomUUID(), StatutNotification.EN_ATTENTE));

        MvcTestResult resultat = envoyer("""
                {"canal": "EMAIL", "destinataire": "client@exemple.fr",
                 "modele": "reset-mot-de-passe", "variables": {"prenom": "Karim"}}
                """);

        assertThat(resultat).hasStatus(HttpStatus.ACCEPTED);
    }

    @Test
    void doitRefuserUnModeleEnvoyeAvecUnSujetEtUnContenu() {
        MvcTestResult resultat = envoyer("""
                {"canal": "EMAIL", "destinataire": "client@exemple.fr",
                 "sujet": "Bienvenue", "contenu": "Merci.", "modele": "bienvenue"}
                """);

        assertThat(resultat).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(resultat).bodyJson().extractingPath("$.erreurs.sujet")
                .isEqualTo("Le sujet vient du modèle : ne l'envoyez pas avec un modèle");
        assertThat(resultat).bodyJson().extractingPath("$.erreurs.contenu")
                .isEqualTo("Le contenu vient du modèle : ne l'envoyez pas avec un modèle");
        verifyNoInteractions(notificationService);
    }

    @Test
    void doitListerLesVariablesManquantesDansLaReponse() {
        when(notificationService.creer(eq(application), any()))
                .thenThrow(new VariablesManquantesException(List.of("prenom", "lien")));

        MvcTestResult resultat = envoyer("""
                {"canal": "EMAIL", "destinataire": "client@exemple.fr", "modele": "reset-mot-de-passe"}
                """);

        assertThat(resultat).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(resultat).bodyJson().extractingPath("$.title").isEqualTo("Variables manquantes");
        assertThat(resultat).bodyJson().extractingPath("$.variablesManquantes").asArray()
                .containsExactly("prenom", "lien");
    }

    @Test
    void doitRefuserUnCanalInconnu() {
        MvcTestResult resultat = envoyer("""
                {"canal": "PIGEON", "destinataire": "client@exemple.fr",
                 "sujet": "Bienvenue", "contenu": "Merci."}
                """);

        assertThat(resultat).hasStatus(HttpStatus.BAD_REQUEST);
        verifyNoInteractions(notificationService);
    }

    @Test
    void doitRenvoyer401SansCleDApi() {
        MvcTestResult resultat = mvc.post().uri("/v1/notifications")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}")
                .exchange();

        assertThat(resultat).hasStatus(HttpStatus.UNAUTHORIZED);
        verifyNoInteractions(notificationService);
    }

    private MvcTestResult envoyer(String corps) {
        return mvc.post().uri("/v1/notifications")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + CLE)
                .contentType(MediaType.APPLICATION_JSON)
                .content(corps)
                .exchange();
    }

        @Test
    void doitRenvoyerLeStatutAJourDeLaNotification() {
        UUID id = UUID.randomUUID();
        Instant creeLe = Instant.parse("2026-12-07T09:58:12Z");
        Instant misAJourLe = Instant.parse("2026-12-07T09:58:14Z");
        when(notificationService.trouver(application, id)).thenReturn(
                new NotificationResponse(id, Canal.EMAIL, StatutNotification.ENVOYEE, creeLe, misAJourLe));

        MvcTestResult resultat = lire(id.toString());

        assertThat(resultat).hasStatus(HttpStatus.OK);
        assertThat(resultat).bodyJson().extractingPath("$.id").isEqualTo(id.toString());
        assertThat(resultat).bodyJson().extractingPath("$.canal").isEqualTo("EMAIL");
        assertThat(resultat).bodyJson().extractingPath("$.statut").isEqualTo("ENVOYEE");
        assertThat(resultat).bodyJson().extractingPath("$.misAJourLe").isEqualTo("2026-12-07T09:58:14Z");
    }

    @Test
    void doitRenvoyer404QuandLaNotificationEstIntrouvable() {
        UUID id = UUID.randomUUID();
        when(notificationService.trouver(application, id)).thenThrow(new NotificationIntrouvableException());

        MvcTestResult resultat = lire(id.toString());

        assertThat(resultat).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(resultat).bodyJson().extractingPath("$.title").isEqualTo("Notification introuvable");
    }

    @Test
    void doitRenvoyer400QuandLIdNEstPasUnUuid() {
        MvcTestResult resultat = lire("pas-un-uuid");

        assertThat(resultat).hasStatus(HttpStatus.BAD_REQUEST);
        verifyNoInteractions(notificationService);
    }

    private MvcTestResult lire(String id) {
        return mvc.get().uri("/v1/notifications/{id}", id)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + CLE)
                .exchange();
    }
}
