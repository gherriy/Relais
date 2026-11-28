package fr.gherriy.relais.api.compte;

import java.time.Instant;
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
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import fr.gherriy.relais.api.compte.dto.CompteResponse;
import fr.gherriy.relais.api.securite.SecurityConfig;

@WebMvcTest(CompteController.class)
@Import(SecurityConfig.class)
class CompteControllerTest {

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private CompteService compteService;

    @Test
    void doitRenvoyerLeCompteDuJetonEtSeulementLui() {
        UUID compteId = UUID.randomUUID();
        when(compteService.consulter(compteId))
                .thenReturn(new CompteResponse(compteId, "Mon projet", "dev@exemple.fr", Instant.now()));

        MvcTestResult resultat = mvc.get().uri("/dashboard/compte")
                .with(jwt().jwt(jeton -> jeton.subject(compteId.toString())))
                .exchange();

        assertThat(resultat).hasStatus(HttpStatus.OK);
        assertThat(resultat).bodyJson().extractingPath("$.id").isEqualTo(compteId.toString());
        assertThat(resultat).bodyJson().extractingPath("$.nomProjet").isEqualTo("Mon projet");
    }

    @Test
    void doitRefuserLeTableauDeBordSansJeton() {
        assertThat(mvc.get().uri("/dashboard/compte")).hasStatus(HttpStatus.UNAUTHORIZED);
        verifyNoInteractions(compteService);
    }

    @Test
    void doitRefuserUnJetonInvalide() {
        when(jwtDecoder.decode("jeton-falsifie")).thenThrow(new BadJwtException("Signature invalide"));

        MvcTestResult resultat = mvc.get().uri("/dashboard/compte")
                .header(HttpHeaders.AUTHORIZATION, "Bearer jeton-falsifie")
                .exchange();

        assertThat(resultat).hasStatus(HttpStatus.UNAUTHORIZED);
        verifyNoInteractions(compteService);
    }

    @Test
    void doitRenvoyer404QuandLeCompteDuJetonNExistePlus() {
        UUID compteId = UUID.randomUUID();
        when(compteService.consulter(compteId)).thenThrow(new CompteIntrouvableException());

        MvcTestResult resultat = mvc.get().uri("/dashboard/compte")
                .with(jwt().jwt(jeton -> jeton.subject(compteId.toString())))
                .exchange();

        assertThat(resultat).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(resultat).bodyJson().extractingPath("$.title").isEqualTo("Compte introuvable");
    }
}
