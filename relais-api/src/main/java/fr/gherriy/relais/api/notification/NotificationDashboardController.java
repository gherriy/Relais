package fr.gherriy.relais.api.notification;

import java.time.Instant;
import java.util.UUID;

import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import fr.gherriy.relais.api.commun.dto.PageResponse;
import fr.gherriy.relais.api.notification.dto.FiltresNotifications;
import fr.gherriy.relais.api.notification.dto.NotificationAccepteeResponse;
import fr.gherriy.relais.api.notification.dto.NotificationDetailResponse;
import fr.gherriy.relais.api.notification.dto.NotificationResumeResponse;
import fr.gherriy.relais.api.notification.dto.StatistiquesResponse;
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

    /** Chiffres du jour : le navigateur envoie son minuit local, par exemple 2026-12-24T23:00:00Z à Paris. */
    @GetMapping("/statistiques")
    public StatistiquesResponse statistiques(@AuthenticationPrincipal Jwt jwt, @RequestParam Instant depuis) {
        return notificationService.statistiques(compteId(jwt), depuis);
    }

    @GetMapping("/{id}")
    public NotificationDetailResponse detail(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return notificationService.detail(compteId(jwt), id);
    }

    /** 202 : la relance est acceptée, l'envoi lui-même se fera plus tard, dans relais-envoi. */
    @PostMapping("/{id}/relance")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public NotificationAccepteeResponse relancer(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return notificationService.relancer(compteId(jwt), id);
    }

    private static UUID compteId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
