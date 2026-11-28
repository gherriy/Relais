package fr.gherriy.relais.api.securite;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.Mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import fr.gherriy.relais.api.securite.dto.ConnexionRequest;
import fr.gherriy.relais.api.securite.dto.ConnexionResponse;

@ExtendWith(MockitoExtension.class)
class ConnexionServiceTest {

    private static final JwtProperties PROPRIETES =
            new JwtProperties("secret-de-test-uniquement-pour-les-tests-automatiques", Duration.ofHours(1));

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private GenerateurJwt generateurJwt;

    private ConnexionService service;

    private final ConnexionRequest demande = new ConnexionRequest("dev@exemple.fr", "motdepasse-solide");

    @BeforeEach
    void preparer() {
        service = new ConnexionService(authenticationManager, generateurJwt, PROPRIETES);
    }

    @Test
    void doitRenvoyerUnJetonPourDesIdentifiantsCorrects() {
        UUID compteId = UUID.randomUUID();
        when(authenticationManager.authenticate(any()))
                .thenReturn(UsernamePasswordAuthenticationToken.authenticated(compteId.toString(), null, List.of()));
        when(generateurJwt.generer(compteId)).thenReturn("jeton-signe");

        ConnexionResponse reponse = service.connecter(demande);

        assertThat(reponse.jeton()).isEqualTo("jeton-signe");
        assertThat(reponse.type()).isEqualTo("Bearer");
        assertThat(reponse.expireDans()).isEqualTo(3600);
    }

    @Test
    void doitTransmettreLEmailEtLeMotDePasseAuGestionnaireDAuthentification() {
        UUID compteId = UUID.randomUUID();
        when(authenticationManager.authenticate(any()))
                .thenReturn(UsernamePasswordAuthenticationToken.authenticated(compteId.toString(), null, List.of()));

        service.connecter(demande);

        ArgumentCaptor<Authentication> tentative = ArgumentCaptor.forClass(Authentication.class);
        verify(authenticationManager).authenticate(tentative.capture());
        assertThat(tentative.getValue().getPrincipal()).isEqualTo("dev@exemple.fr");
        assertThat(tentative.getValue().getCredentials()).isEqualTo("motdepasse-solide");
    }

    @Test
    void doitRefuserDesIdentifiantsIncorrectsAvecUnMessageNeutre() {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("Bad credentials"));

        assertThatThrownBy(() -> service.connecter(demande))
                .isInstanceOf(IdentifiantsInvalidesException.class)
                .hasMessage("Email ou mot de passe incorrect");

        verifyNoInteractions(generateurJwt);
    }
}
