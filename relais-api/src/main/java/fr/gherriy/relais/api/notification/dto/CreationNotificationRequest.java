package fr.gherriy.relais.api.notification.dto;

import java.util.Map;

import fr.gherriy.relais.api.notification.Canal;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@SujetEtContenuOuModele
public record CreationNotificationRequest(
        @NotNull(message = "Le canal est obligatoire (EMAIL)")
        Canal canal,

        @NotBlank(message = "Le destinataire est obligatoire")
        @Email(message = "Le destinataire doit être une adresse email valide")
        @Size(max = 320, message = "Le destinataire ne doit pas dépasser 320 caractères")
        String destinataire,

        @Schema(description = "Obligatoire sans modèle, interdit avec un modèle", example = "Bienvenue")
        @Size(max = 255, message = "Le sujet ne doit pas dépasser 255 caractères")
        String sujet,

        @Schema(description = "Obligatoire sans modèle, interdit avec un modèle", example = "Merci pour votre inscription.")
        @Size(max = 100_000, message = "Le contenu ne doit pas dépasser 100 000 caractères")
        String contenu,

        @Schema(description = "Code d'un modèle du compte, à la place du sujet et du contenu",
                example = "reset-mot-de-passe")
        @Size(max = 64, message = "Le code du modèle ne doit pas dépasser 64 caractères")
        String modele,

        @Schema(description = "Valeurs des variables {{nom}} du modèle", example = "{\"prenom\": \"Karim\"}")
        @Size(max = 50, message = "50 variables au maximum")
        Map<String, @Size(max = 2_000, message = "Une variable ne doit pas dépasser 2 000 caractères") String> variables) {

    /** Variables reçues, ou aucune si le champ est absent. */
    public Map<String, String> variablesOuAucune() {
        return variables == null ? Map.of() : variables;
    }

    // Le destinataire, le contenu et les variables ne doivent jamais apparaître dans les logs.
    @Override
    public String toString() {
        return "CreationNotificationRequest[canal=" + canal + ", modele=" + modele + "]";
    }
}
