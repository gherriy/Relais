package fr.gherriy.relais.api.securite;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

import org.springframework.http.HttpHeaders;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.preauth.PreAuthenticatedAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

import fr.gherriy.relais.api.cleapi.AuthentificationCleApiService;
import fr.gherriy.relais.api.cleapi.CleApiAuthentifiee;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Reconnaît une application grâce à sa clé d'API. Volontairement sans @Component :
 * Spring Boot appliquerait sinon ce filtre à toutes les routes, en dehors de la chaîne de sécurité.
 */
public class FiltreCleApi extends OncePerRequestFilter {

    private static final String PREFIXE_BEARER = "Bearer ";
    private static final String PREFIXE_CLE = "rl_";

    private final AuthentificationCleApiService authentificationCleApiService;

    public FiltreCleApi(AuthentificationCleApiService authentificationCleApiService) {
        this.authentificationCleApiService = authentificationCleApiService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest requete, HttpServletResponse reponse, FilterChain chaine)
            throws ServletException, IOException {
        lireCle(requete)
                .flatMap(authentificationCleApiService::authentifier)
                .ifPresent(FiltreCleApi::enregistrer);
        chaine.doFilter(requete, reponse);
    }

    private static Optional<String> lireCle(HttpServletRequest requete) {
        return Optional.ofNullable(requete.getHeader(HttpHeaders.AUTHORIZATION))
                .filter(entete -> entete.regionMatches(true, 0, PREFIXE_BEARER, 0, PREFIXE_BEARER.length()))
                .map(entete -> entete.substring(PREFIXE_BEARER.length()).trim())
                .filter(cle -> cle.startsWith(PREFIXE_CLE));
    }

    private static void enregistrer(CleApiAuthentifiee application) {
        SecurityContext contexte = SecurityContextHolder.createEmptyContext();
        contexte.setAuthentication(new PreAuthenticatedAuthenticationToken(application, null, List.of()));
        SecurityContextHolder.setContext(contexte);
    }
}
