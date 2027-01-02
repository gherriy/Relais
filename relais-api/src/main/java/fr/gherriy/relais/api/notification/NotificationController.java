package fr.gherriy.relais.api.notification;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import fr.gherriy.relais.api.cleapi.CleApiAuthentifiee;
import fr.gherriy.relais.api.notification.dto.CreationNotificationRequest;
import fr.gherriy.relais.api.notification.dto.NotificationAccepteeResponse;
import fr.gherriy.relais.api.notification.dto.NotificationResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "Notifications", description = "Envoyer une notification et suivre son statut")
@RestController
@RequestMapping("/v1/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @Operation(summary = "Envoyer une notification",
            description = "La notification est enregistrée puis envoyée en arrière-plan, avec 3 essais au maximum. "
                    + "Donnez soit sujet et contenu, soit le code d'un modèle et ses variables.")
    @ApiResponse(responseCode = "202", description = "Notification acceptée, en attente d'envoi")
    @ApiResponse(responseCode = "400", description = "Champ manquant ou invalide (détail par champ dans erreurs), "
            + "modèle inconnu ou variables manquantes (liste dans variablesManquantes)")
    @ApiResponse(responseCode = "401", description = "Clé d'API absente, inconnue ou révoquée")
    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public NotificationAccepteeResponse envoyer(@AuthenticationPrincipal CleApiAuthentifiee application,
            @Valid @RequestBody CreationNotificationRequest demande) {
        return notificationService.creer(application, demande);
    }

    @Operation(summary = "Suivre une notification", description = "Statut actuel : EN_ATTENTE, ENVOYEE ou ECHEC.")
    @ApiResponse(responseCode = "200", description = "Statut de la notification")
    @ApiResponse(responseCode = "401", description = "Clé d'API absente, inconnue ou révoquée")
    @ApiResponse(responseCode = "404", description = "Notification inconnue ou d'un autre compte")
    @GetMapping("/{id}")
    public NotificationResponse trouver(@AuthenticationPrincipal CleApiAuthentifiee application,
            @PathVariable UUID id) {
        return notificationService.trouver(application, id);
    }
}
