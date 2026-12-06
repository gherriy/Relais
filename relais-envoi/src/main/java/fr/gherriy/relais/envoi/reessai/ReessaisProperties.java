package fr.gherriy.relais.envoi.reessai;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Réglage des réessais : nombre total d'essais (le premier compris), délai avant le premier réessai,
 * et facteur appliqué au délai à chaque nouvel essai.
 */
@ConfigurationProperties("relais.envoi.reessais")
public record ReessaisProperties(int essais, Duration delaiInitial, double multiplicateur) {

    public ReessaisProperties {
        if (essais < 1) {
            throw new IllegalArgumentException("relais.envoi.reessais.essais doit valoir au moins 1");
        }
        if (delaiInitial == null || delaiInitial.isNegative()) {
            throw new IllegalArgumentException("relais.envoi.reessais.delai-initial doit être une durée positive");
        }
        if (multiplicateur < 1) {
            throw new IllegalArgumentException("relais.envoi.reessais.multiplicateur doit valoir au moins 1");
        }
    }
}
