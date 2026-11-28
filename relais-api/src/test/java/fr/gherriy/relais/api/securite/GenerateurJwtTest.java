package fr.gherriy.relais.api.securite;

import java.time.Duration;
import java.util.UUID;

import javax.crypto.SecretKey;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;

class GenerateurJwtTest {

    private static final JwtProperties PROPRIETES =
            new JwtProperties("secret-de-test-uniquement-pour-les-tests-automatiques", Duration.ofHours(1));

    private final JwtConfig config = new JwtConfig();
    private final SecretKey cle = config.cleSignatureJwt(PROPRIETES);
    private final GenerateurJwt generateur = new GenerateurJwt(config.jwtEncoder(cle), PROPRIETES);
    private final JwtDecoder decodeur = config.jwtDecoder(cle);

    @Test
    void doitMettreLIdDuCompteDansLeSujet() {
        UUID compteId = UUID.randomUUID();

        Jwt jwt = decodeur.decode(generateur.generer(compteId));

        assertThat(jwt.getSubject()).isEqualTo(compteId.toString());
    }

    @Test
    void doitExpirerApresLaDureeConfiguree() {
        Jwt jwt = decodeur.decode(generateur.generer(UUID.randomUUID()));

        assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt())).isEqualTo(Duration.ofHours(1));
    }

    @Test
    void doitRefuserUnJetonSigneAvecUnAutreSecret() {
        JwtProperties autresProprietes =
                new JwtProperties("un-autre-secret-de-test-de-plus-de-32-caracteres", Duration.ofHours(1));
        JwtDecoder autreDecodeur = config.jwtDecoder(config.cleSignatureJwt(autresProprietes));
        String jeton = generateur.generer(UUID.randomUUID());

        assertThatThrownBy(() -> autreDecodeur.decode(jeton)).isInstanceOf(JwtException.class);
    }

    @Test
    void doitRefuserUnJetonModifie() {
        String jeton = generateur.generer(UUID.randomUUID());
        String[] parties = jeton.split("\\.");
        String faux = parties[0] + "." + parties[1] + "." + new StringBuilder(parties[2]).reverse();

        assertThatThrownBy(() -> decodeur.decode(faux)).isInstanceOf(JwtException.class);
    }
}
