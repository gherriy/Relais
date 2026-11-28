package fr.gherriy.relais.api.compte;

import java.util.UUID;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import fr.gherriy.relais.api.compte.dto.CompteResponse;

@RestController
@RequestMapping("/dashboard/compte")
public class CompteController {

    private final CompteService compteService;

    public CompteController(CompteService compteService) {
        this.compteService = compteService;
    }

    @GetMapping
    public CompteResponse consulter(@AuthenticationPrincipal Jwt jwt) {
        return compteService.consulter(UUID.fromString(jwt.getSubject()));
    }
}
