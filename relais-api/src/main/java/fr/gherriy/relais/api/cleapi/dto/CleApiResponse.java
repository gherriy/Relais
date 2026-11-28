package fr.gherriy.relais.api.cleapi.dto;

import java.time.Instant;
import java.util.UUID;

import fr.gherriy.relais.api.cleapi.CleApi;
import fr.gherriy.relais.api.cleapi.Environnement;

public record CleApiResponse(UUID id, String nom, Environnement environnement, String prefixe, Instant creeLe,
        Instant derniereUtilisationLe, Instant revoqueeLe) {

    public static CleApiResponse depuis(CleApi cle) {
        return new CleApiResponse(cle.getId(), cle.getNom(), cle.getEnvironnement(), cle.getPrefixe(),
                cle.getCreeLe(), cle.getDerniereUtilisationLe(), cle.getRevoqueeLe());
    }
}
