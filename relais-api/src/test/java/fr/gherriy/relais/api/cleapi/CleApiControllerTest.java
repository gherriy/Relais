package fr.gherriy.relais.api.cleapi;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import fr.gherriy.relais.api.cleapi.dto.CleApiResponse;
import fr.gherriy.relais.api.cleapi.dto.CleCreeeResponse;
import fr.gherriy.relais.api.commun.dto.PageResponse;
import fr.gherriy.relais.api.securite.SecurityConfig;

@WebMvcTest(CleApiController.class)
@Import(SecurityConfig.class)
class CleApiControllerTest {

    private final UUID compteId = UUID.randomUUID();

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private CleApiService cleApiService;

    @Test
    void doitCreerUneCleEtRenvoyerSaValeurAvecUn201() {
        UUID cleId = UUID.randomUUID();
        when(cleApiService.creer(eq(compteId), any())).thenReturn(new CleCreeeResponse(cleId, "Site web",
                Environnement.LIVE, "rl_live_abcdef", "rl_live_abcdefSECRET", Instant.now()));

        MvcTestResult resultat = mvc.post().uri("/dashboard/cles").with(connecte())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"nom": "Site web", "environnement": "LIVE"}
                        """)
                .exchange();

        assertThat(resultat).hasStatus(HttpStatus.CREATED);
        assertThat(resultat).bodyJson().extractingPath("$.cle").isEqualTo("rl_live_abcdefSECRET");
        assertThat(resultat).bodyJson().extractingPath("$.environnement").isEqualTo("LIVE");
    }

    @Test
    void doitRefuserUneCreationSansMode() {
        MvcTestResult resultat = mvc.post().uri("/dashboard/cles").with(connecte())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"nom": "Site web"}
                        """)
                .exchange();

        assertThat(resultat).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(resultat).bodyJson().extractingPath("$.erreurs.environnement")
                .isEqualTo("Le mode est obligatoire (TEST ou LIVE)");
        verifyNoInteractions(cleApiService);
    }

    @Test
    void doitListerLesClesDuCompteDuJetonSansLeurValeur() {
        CleApiResponse cle = new CleApiResponse(UUID.randomUUID(), "Site web", Environnement.TEST, "rl_test_abcdef",
                Instant.now(), null, null);
        when(cleApiService.lister(eq(compteId), any())).thenReturn(new PageResponse<>(List.of(cle), 0, 20, 1, 1));

        MvcTestResult resultat = mvc.get().uri("/dashboard/cles").with(connecte()).exchange();

        assertThat(resultat).hasStatus(HttpStatus.OK);
        assertThat(resultat).bodyJson().extractingPath("$.contenu[0].prefixe").isEqualTo("rl_test_abcdef");
        assertThat(resultat).bodyJson().extractingPath("$.totalElements").isEqualTo(1);
        assertThat(resultat).bodyJson().doesNotHavePath("$.contenu[0].cle");
        assertThat(resultat).bodyJson().doesNotHavePath("$.contenu[0].hash");
    }

    @Test
    void doitLimiterLaTailleDesPagesA100() {
        when(cleApiService.lister(eq(compteId), any())).thenReturn(new PageResponse<>(List.of(), 0, 100, 0, 0));

        mvc.get().uri("/dashboard/cles?size=1000").with(connecte()).exchange();

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(cleApiService).lister(eq(compteId), pageable.capture());
        assertThat(pageable.getValue().getPageSize()).isEqualTo(100);
    }

    @Test
    void doitRevoquerUneCleAvecUn204() {
        UUID cleId = UUID.randomUUID();

        MvcTestResult resultat = mvc.delete().uri("/dashboard/cles/{id}", cleId).with(connecte()).exchange();

        assertThat(resultat).hasStatus(HttpStatus.NO_CONTENT);
        verify(cleApiService).revoquer(compteId, cleId);
    }

    @Test
    void doitRenvoyer404PourLaCleDUnAutreCompte() {
        UUID cleDUnAutre = UUID.randomUUID();
        doThrow(new CleApiIntrouvableException()).when(cleApiService).revoquer(compteId, cleDUnAutre);

        MvcTestResult resultat = mvc.delete().uri("/dashboard/cles/{id}", cleDUnAutre).with(connecte()).exchange();

        assertThat(resultat).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(resultat).bodyJson().extractingPath("$.title").isEqualTo("Clé d'API introuvable");
    }

    @Test
    void doitRefuserLaGestionDesClesSansJeton() {
        assertThat(mvc.get().uri("/dashboard/cles")).hasStatus(HttpStatus.UNAUTHORIZED);
        verifyNoInteractions(cleApiService);
    }

    private RequestPostProcessor connecte() {
        return jwt().jwt(jeton -> jeton.subject(compteId.toString()));
    }
}
