package fr.gherriy.relais.api.compte.dto;

import java.time.Instant;
import java.util.UUID;

public record CompteResponse(UUID id, String nomProjet, String email, Instant creeLe) {
}
