package fr.gherriy.relais.api.cleapi;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;

import fr.gherriy.relais.api.compte.Compte;

class CleApiTest {

    private final Compte compte = new Compte("Mon projet", "dev@exemple.fr", "hash-bcrypt");

    @Test
    void doitGarderLaDateDeLaPremiereRevocation() throws InterruptedException {
        CleApi cle = new CleApi(compte, "Site web", Environnement.TEST, "rl_test_abcdef", "hash");

        cle.revoquer();
        Instant premiereRevocation = cle.getRevoqueeLe();
        Thread.sleep(5);
        cle.revoquer();

        assertThat(cle.getRevoqueeLe()).isEqualTo(premiereRevocation);
    }
}
