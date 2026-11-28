package fr.gherriy.relais.api.securite;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import fr.gherriy.relais.api.securite.dto.ConnexionResponse;

@WebMvcTest(ConnexionController.class)
@Import(SecurityConfig.class)
class ConnexionControllerTest {

    private static final String DEMANDE_VALIDE = """
            {"email": "dev@exemple.fr", "motDePasse": "motdepasse-solide"}
            """;

    @Autowired
    private MockMvcTester mvc;
    @MockitoBean
    private JwtDecoder jwtDecoder;
    @MockitoBean
    private ConnexionService connexionService;

    @Test
    void doitRenvoyerLeJetonSansAuthentificationPrealable() {
        when(connexionService.connecter(any())).thenReturn(new ConnexionResponse("jeton-signe", "Bearer", 3600));

        MvcTestResult resultat = connecter(DEMANDE_VALIDE);

        assertThat(resultat).hasStatus(HttpStatus.OK);
        assertThat(resultat).bodyJson().extractingPath("$.jeton").isEqualTo("jeton-signe");
        assertThat(resultat).bodyJson().extractingPath("$.type").isEqualTo("Bearer");
        assertThat(resultat).bodyJson().extractingPath("$.expireDans").isEqualTo(3600);
    }

    @Test
    void doitRenvoyer401AvecUnMessageNeutrePourDesIdentifiantsIncorrects() {
        when(connexionService.connecter(any()))
                .thenThrow(new IdentifiantsInvalidesException(new BadCredentialsException("Bad credentials")));

        MvcTestResult resultat = connecter(DEMANDE_VALIDE);

        assertThat(resultat).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(resultat).bodyJson().extractingPath("$.title").isEqualTo("Identifiants invalides");
        assertThat(resultat).bodyJson().extractingPath("$.detail").isEqualTo("Email ou mot de passe incorrect");
    }

    @Test
    void doitRenvoyer400QuandLesChampsSontInvalides() {
        MvcTestResult resultat = connecter("""
                {"email": "pas-un-email", "motDePasse": ""}
                """);

        assertThat(resultat).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(resultat).bodyJson().extractingPath("$.erreurs.email").isEqualTo("L'email n'est pas valide");
        assertThat(resultat).bodyJson().extractingPath("$.erreurs.motDePasse")
                .isEqualTo("Le mot de passe est obligatoire");
        verifyNoInteractions(connexionService);
    }

    private MvcTestResult connecter(String corps) {
        return mvc.post().uri("/auth/connexion")
                .contentType(MediaType.APPLICATION_JSON)
                .content(corps)
                .exchange();
    }
}
