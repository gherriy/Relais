package fr.gherriy.relais.api.modele;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;

class GabaritTest {

    @Test
    void doitTrouverLesVariablesDansLOrdreSansDoublon() {
        assertThat(Gabarit.variables("Bonjour {{prenom}}, voici {{lien}}. À bientôt {{prenom}} !"))
                .containsExactly("prenom", "lien");
    }

    @Test
    void doitTolererLesEspacesAutourDuNom() {
        assertThat(Gabarit.variables("Bonjour {{ prenom }}")).containsExactly("prenom");
    }

    @Test
    void doitIgnorerCeQuiNEstPasUneVariable() {
        assertThat(Gabarit.variables("{prenom} {{}} {{2fa}} {{nom complet}}")).isEmpty();
    }

    @Test
    void doitRemplacerChaqueVariableParSaValeur() {
        String rendu = Gabarit.rendre("Bonjour {{prenom}}, {{ prenom }} !", Map.of("prenom", "Karim"));

        assertThat(rendu).isEqualTo("Bonjour Karim, Karim !");
    }

    @Test
    void doitRecopierTelleQuelleUneValeurAvecDesCaracteresSpeciaux() {
        String rendu = Gabarit.rendre("Total : {{montant}}", Map.of("montant", "$12 \\ {{autre}}"));

        assertThat(rendu).isEqualTo("Total : $12 \\ {{autre}}");
    }
}
