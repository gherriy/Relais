package fr.gherriy.relais.api.modele.dto;

import fr.gherriy.relais.api.notification.Canal;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Création ou modification complète d'un modèle (PUT remplace tous les champs). */
public record ModeleRequest(
        @NotBlank(message = "Le nom du modèle est obligatoire")
        @Size(max = 100, message = "Le nom ne doit pas dépasser 100 caractères")
        String nom,

        @NotBlank(message = "Le code est obligatoire")
        @Size(max = 64, message = "Le code ne doit pas dépasser 64 caractères")
        @Pattern(regexp = "^[a-z0-9]+(-[a-z0-9]+)*$",
                message = "Le code ne contient que des minuscules, des chiffres et des tirets (ex. reset-mot-de-passe)")
        String code,

        @NotNull(message = "Le canal est obligatoire (EMAIL)")
        Canal canal,

        @NotBlank(message = "L'objet est obligatoire")
        @Size(max = 255, message = "L'objet ne doit pas dépasser 255 caractères")
        String objet,

        @NotBlank(message = "Le message est obligatoire")
        @Size(max = 100_000, message = "Le message ne doit pas dépasser 100 000 caractères")
        String message) {
}
