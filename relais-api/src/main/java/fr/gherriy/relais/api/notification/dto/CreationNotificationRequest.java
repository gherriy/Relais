package fr.gherriy.relais.api.notification.dto;

import fr.gherriy.relais.api.notification.Canal;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreationNotificationRequest(
        @NotNull(message = "Le canal est obligatoire (EMAIL)")
        Canal canal,

        @NotBlank(message = "Le destinataire est obligatoire")
        @Email(message = "Le destinataire doit être une adresse email valide")
        @Size(max = 320, message = "Le destinataire ne doit pas dépasser 320 caractères")
        String destinataire,

        @NotBlank(message = "Le sujet est obligatoire")
        @Size(max = 255, message = "Le sujet ne doit pas dépasser 255 caractères")
        String sujet,

        @NotBlank(message = "Le contenu est obligatoire")
        @Size(max = 100_000, message = "Le contenu ne doit pas dépasser 100 000 caractères")
        String contenu) {

    // Le destinataire et le contenu ne doivent jamais apparaître dans les logs.
    @Override
    public String toString() {
        return "CreationNotificationRequest[canal=" + canal + "]";
    }
}
