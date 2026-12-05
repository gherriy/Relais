package fr.gherriy.relais.api.securite;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import fr.gherriy.relais.api.cleapi.AuthentificationCleApiService;
import fr.gherriy.relais.api.cleapi.CleApiAuthentifiee;
import fr.gherriy.relais.api.cleapi.Environnement;

@WebMvcTest(SecuriteCleApiConfigTest.ControleurDeTest.class)
@Import({ SecurityConfig.class, SecuriteCleApiConfig.class, PointEntreeCleApi.class,
        SecuriteCleApiConfigTest.ControleurDeTest.class })
class SecuriteCleApiConfigTest {

    private static final String CLE = "rl_test_secret";

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private AuthentificationCleApiService authentificationCleApiService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void doitDonnerAccesALApplicationReconnue() {
        CleApiAuthentifiee application =
                new CleApiAuthentifiee(UUID.randomUUID(), UUID.randomUUID(), Environnement.TEST);
        when(authentificationCleApiService.authentifier(CLE)).thenReturn(Optional.of(application));

        MvcTestResult resultat = appeler("/v1/test-cle", CLE);

        assertThat(resultat).hasStatus(HttpStatus.OK);
        assertThat(resultat).bodyJson().extractingPath("$.compteId").isEqualTo(application.compteId().toString());
        assertThat(resultat).bodyJson().extractingPath("$.environnement").isEqualTo("TEST");
    }

    @Test
    void doitRenvoyerUn401AuFormatUniqueSansCle() {
        MvcTestResult resultat = mvc.get().uri("/v1/test-cle").exchange();

        verifierRefus(resultat);
    }

    @Test
    void doitRenvoyerLeMeme401PourUneCleInconnueOuRevoquee() {
        when(authentificationCleApiService.authentifier(CLE)).thenReturn(Optional.empty());

        verifierRefus(appeler("/v1/test-cle", CLE));
    }

    @Test
    void doitRefuserUnJwtSurLesRoutesV1() {
        verifierRefus(appeler("/v1/test-cle", "eyJhbGciOiJIUzI1NiJ9.contenu.signature"));
        verifyNoInteractions(authentificationCleApiService, jwtDecoder);
    }

    @Test
    void doitRefuserUneCleDApiSurLeTableauDeBord() {
        when(jwtDecoder.decode(CLE)).thenThrow(new BadJwtException("Pas un JWT"));

        assertThat(appeler("/dashboard/compte", CLE)).hasStatus(HttpStatus.UNAUTHORIZED);
        verifyNoInteractions(authentificationCleApiService);
    }

    private MvcTestResult appeler(String route, String jeton) {
        return mvc.get().uri(route).header(HttpHeaders.AUTHORIZATION, "Bearer " + jeton).exchange();
    }

    private static void verifierRefus(MvcTestResult resultat) {
        assertThat(resultat).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(resultat.getResponse().getHeader(HttpHeaders.WWW_AUTHENTICATE)).isEqualTo("Bearer");
        assertThat(resultat).bodyJson().extractingPath("$.title").isEqualTo("Clé d'API invalide");
        assertThat(resultat).bodyJson().extractingPath("$.detail").isEqualTo("Clé d'API manquante ou invalide");
    }

    /** Route réservée aux tests : vérifie le filtre sans dépendre d'une route métier. */
    @RestController
    static class ControleurDeTest {

        @GetMapping("/v1/test-cle")
        CleApiAuthentifiee application(@AuthenticationPrincipal CleApiAuthentifiee application) {
            return application;
        }
    }
}
