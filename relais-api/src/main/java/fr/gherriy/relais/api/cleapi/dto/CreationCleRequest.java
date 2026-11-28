package fr.gherriy.relais.api.cleapi.dto;

import fr.gherriy.relais.api.cleapi.Environnement;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreationCleRequest(
        @NotBlank(message = "Le nom de la clé est obligatoire")
        @Size(max = 100, message = "Le nom de la clé ne doit pas dépasser 100 caractères")
        String nom,

        @NotNull(message = "Le mode est obligatoire (TEST ou LIVE)")
        Environnement environnement) {
}
