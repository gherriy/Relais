package fr.gherriy.relais.api.notification;

import java.util.UUID;

import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import fr.gherriy.relais.api.commun.dto.PageResponse;
import fr.gherriy.relais.api.notification.dto.FiltresNotifications;
import fr.gherriy.relais.api.notification.dto.NotificationDetailResponse;
import fr.gherriy.relais.api.notification.dto.NotificationResumeResponse;
import jakarta.validation.Valid;

/** Suivi des envois dans le tableau de bord (authentification par JWT). */
@RestController
@RequestMapping("/dashboard/notifications")
public class NotificationDashboardController {

    private final NotificationService notificationService;

    public NotificationDashboardController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public PageResponse<NotificationResumeResponse> lister(@AuthenticationPrincipal Jwt jwt,
            @Valid FiltresNotifications filtres, @PageableDefault(size = 20) Pageable pageable) {
        return notificationService.lister(compteId(jwt), filtres, pageable);
    }

    @GetMapping("/{id}")
    public NotificationDetailResponse detail(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return notificationService.detail(compteId(jwt), id);
    }

    private static UUID compteId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
