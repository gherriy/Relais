package fr.gherriy.relais.api.securite;

import java.time.Duration;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;

import fr.gherriy.relais.api.securite.dto.ConnexionRequest;
import fr.gherriy.relais.api.securite.dto.ConnexionResponse;

@Service
public class ConnexionService {

    private static final Logger log = LoggerFactory.getLogger(ConnexionService.class);
    private static final String TYPE_JETON = "Bearer";

    private final AuthenticationManager authenticationManager;
    private final GenerateurJwt generateurJwt;
    private final Duration dureeJeton;

    public ConnexionService(AuthenticationManager authenticationManager, GenerateurJwt generateurJwt,
            JwtProperties proprietes) {
        this.authenticationManager = authenticationManager;
        this.generateurJwt = generateurJwt;
        this.dureeJeton = proprietes.duree();
    }

    public ConnexionResponse connecter(ConnexionRequest demande) {
        Authentication authentification;
        try {
            authentification = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(demande.email(), demande.motDePasse()));
        } catch (AuthenticationException e) {
            log.info("Connexion refusée : identifiants invalides");
            throw new IdentifiantsInvalidesException(e);
        }

        UUID compteId = UUID.fromString(authentification.getName());
        log.info("Connexion réussie : compteId={}", compteId);
        return new ConnexionResponse(generateurJwt.generer(compteId), TYPE_JETON, dureeJeton.toSeconds());
    }
}
