package fr.gherriy.relais.api.cleapi;

import java.util.UUID;

/**
 * Application reconnue grâce à sa clé d'API. Ne contient ni la clé ni son hash.
 */
public record CleApiAuthentifiee(UUID cleId, UUID compteId, Environnement environnement) {
}
