package fr.gherriy.relais.api.modele.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import fr.gherriy.relais.api.modele.Modele;
import fr.gherriy.relais.api.modele.ModeleService;
import fr.gherriy.relais.api.notification.Canal;

public record ModeleResponse(UUID id, String nom, String code, Canal canal, String objet, String message,
        List<String> variables, Instant creeLe, Instant modifieLe) {

    public static ModeleResponse depuis(Modele modele) {
        return new ModeleResponse(modele.getId(), modele.getNom(), modele.getCode(), modele.getCanal(),
                modele.getObjet(), modele.getMessage(), List.copyOf(ModeleService.variablesDe(modele)),
                modele.getCreeLe(), modele.getModifieLe());
    }
}
