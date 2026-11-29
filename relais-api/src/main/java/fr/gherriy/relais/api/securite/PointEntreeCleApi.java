package fr.gherriy.relais.api.securite;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerExceptionResolver;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Répond 401 sur /v1/** en passant par le GestionnaireErreurs, pour garder un format d'erreur unique.
 */
@Component
public class PointEntreeCleApi implements AuthenticationEntryPoint {

    private final HandlerExceptionResolver resolveur;

    public PointEntreeCleApi(@Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolveur) {
        this.resolveur = resolveur;
    }

    @Override
    public void commence(HttpServletRequest requete, HttpServletResponse reponse, AuthenticationException exception) {
        reponse.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        reponse.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        resolveur.resolveException(requete, reponse, null, new CleApiInvalideException());
    }
}
