package fr.gherriy.relais.api.cleapi.dto;

import java.time.Instant;
import java.util.UUID;

import fr.gherriy.relais.api.cleapi.Environnement;

/**
 * Réponse à la création d'une clé : seul endroit où la valeur complète apparaît.
 */
public record CleCreeeResponse(UUID id, String nom, Environnement environnement, String prefixe, String cle,
        Instant creeLe) {

    @Override
    public String toString() {
        return "CleCreeeResponse[id=" + id + ", prefixe=" + prefixe + "]";
    }
}
