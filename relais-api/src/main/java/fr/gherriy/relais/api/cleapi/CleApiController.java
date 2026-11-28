package fr.gherriy.relais.api.cleapi;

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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import fr.gherriy.relais.api.cleapi.dto.CleApiResponse;
import fr.gherriy.relais.api.cleapi.dto.CleCreeeResponse;
import fr.gherriy.relais.api.cleapi.dto.CreationCleRequest;
import fr.gherriy.relais.api.commun.dto.PageResponse;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/dashboard/cles")
public class CleApiController {

    private final CleApiService cleApiService;

    public CleApiController(CleApiService cleApiService) {
        this.cleApiService = cleApiService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CleCreeeResponse creer(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreationCleRequest demande) {
        return cleApiService.creer(compteId(jwt), demande);
    }

    @GetMapping
    public PageResponse<CleApiResponse> lister(@AuthenticationPrincipal Jwt jwt,
            @PageableDefault(size = 20) Pageable pageable) {
        return cleApiService.lister(compteId(jwt), pageable);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revoquer(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        cleApiService.revoquer(compteId(jwt), id);
    }

    private static UUID compteId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
