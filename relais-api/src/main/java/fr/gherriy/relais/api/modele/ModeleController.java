package fr.gherriy.relais.api.modele;

import java.util.UUID;

import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import fr.gherriy.relais.api.commun.dto.PageResponse;
import fr.gherriy.relais.api.modele.dto.ModeleRequest;
import fr.gherriy.relais.api.modele.dto.ModeleResponse;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/dashboard/modeles")
public class ModeleController {

    private final ModeleService modeleService;

    public ModeleController(ModeleService modeleService) {
        this.modeleService = modeleService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ModeleResponse creer(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ModeleRequest demande) {
        return modeleService.creer(compteId(jwt), demande);
    }

    @GetMapping
    public PageResponse<ModeleResponse> lister(@AuthenticationPrincipal Jwt jwt,
            @PageableDefault(size = 50) Pageable pageable) {
        return modeleService.lister(compteId(jwt), pageable);
    }

    @GetMapping("/{id}")
    public ModeleResponse trouver(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return modeleService.trouver(compteId(jwt), id);
    }

    @PutMapping("/{id}")
    public ModeleResponse modifier(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @Valid @RequestBody ModeleRequest demande) {
        return modeleService.modifier(compteId(jwt), id, demande);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        modeleService.supprimer(compteId(jwt), id);
    }

    private static UUID compteId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
