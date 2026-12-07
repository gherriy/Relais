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
import jakarta.validation.Valid;

@RestController
@RequestMapping("/v1/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public NotificationAccepteeResponse envoyer(@AuthenticationPrincipal CleApiAuthentifiee application,
            @Valid @RequestBody CreationNotificationRequest demande) {
        return notificationService.creer(application, demande);
    }

    @GetMapping("/{id}")
    public NotificationResponse trouver(@AuthenticationPrincipal CleApiAuthentifiee application,
            @PathVariable UUID id) {
        return notificationService.trouver(application, id);
    }
}
