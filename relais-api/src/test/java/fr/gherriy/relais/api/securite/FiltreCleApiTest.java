package fr.gherriy.relais.api.securite;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import fr.gherriy.relais.api.cleapi.AuthentificationCleApiService;
import fr.gherriy.relais.api.cleapi.CleApiAuthentifiee;
import fr.gherriy.relais.api.cleapi.Environnement;

@ExtendWith(MockitoExtension.class)
class FiltreCleApiTest {

    private static final String CLE = "rl_live_secret";

    private final CleApiAuthentifiee application =
            new CleApiAuthentifiee(UUID.randomUUID(), UUID.randomUUID(), Environnement.LIVE);
    private final MockHttpServletRequest requete = new MockHttpServletRequest("POST", "/v1/notifications");
    private final MockFilterChain chaine = new MockFilterChain();

    @Mock
    private AuthentificationCleApiService authentificationCleApiService;

    private FiltreCleApi filtre;

    @BeforeEach
    void preparer() {
        SecurityContextHolder.clearContext();
        filtre = new FiltreCleApi(authentificationCleApiService);
    }

    @AfterEach
    void nettoyer() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void doitReconnaitreLApplicationAvecUneCleValide() throws Exception {
        when(authentificationCleApiService.authentifier(CLE)).thenReturn(Optional.of(application));

        Authentication authentification = filtrer("Bearer " + CLE);

        assertThat(authentification.isAuthenticated()).isTrue();
        assertThat(authentification.getPrincipal()).isEqualTo(application);
        assertThat(authentification.getCredentials()).isNull();
    }

    @Test
    void doitAccepterLeMotBearerEnMinuscules() throws Exception {
        when(authentificationCleApiService.authentifier(CLE)).thenReturn(Optional.of(application));

        assertThat(filtrer("bearer " + CLE)).isNotNull();
    }

    @Test
    void neDoitPasAuthentifierUneCleInconnueOuRevoquee() throws Exception {
        when(authentificationCleApiService.authentifier(CLE)).thenReturn(Optional.empty());

        assertThat(filtrer("Bearer " + CLE)).isNull();
    }

    @Test
    void neDoitPasAuthentifierSansEnTete() throws Exception {
        assertThat(filtrer(null)).isNull();
        verifyNoInteractions(authentificationCleApiService);
    }

    @Test
    void neDoitPasChercherUnJetonQuiNEstPasUneCleRelais() throws Exception {
        assertThat(filtrer("Bearer eyJhbGciOiJIUzI1NiJ9.contenu.signature")).isNull();
        verifyNoInteractions(authentificationCleApiService);
    }

    @Test
    void neDoitPasAccepterUneCleSansLeMotBearer() throws Exception {
        assertThat(filtrer(CLE)).isNull();
        verifyNoInteractions(authentificationCleApiService);
    }

    private Authentication filtrer(String entete) throws Exception {
        if (entete != null) {
            requete.addHeader(HttpHeaders.AUTHORIZATION, entete);
        }
        filtre.doFilter(requete, new MockHttpServletResponse(), chaine);
        assertThat(chaine.getRequest()).as("la requête continue dans la chaîne").isNotNull();
        return SecurityContextHolder.getContext().getAuthentication();
    }
}
