package fr.gherriy.relais.api.securite;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

@Component
public class GenerateurJwt {

    private final JwtEncoder jwtEncoder;
    private final Duration duree;

    public GenerateurJwt(JwtEncoder jwtEncoder, JwtProperties proprietes) {
        this.jwtEncoder = jwtEncoder;
        this.duree = proprietes.duree();
    }

    public String generer(UUID compteId) {
        Instant maintenant = Instant.now();
        JwtClaimsSet contenu = JwtClaimsSet.builder()
                .subject(compteId.toString())
                .issuedAt(maintenant)
                .expiresAt(maintenant.plus(duree))
                .build();
        JwsHeader entete = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(entete, contenu)).getTokenValue();
    }
}
