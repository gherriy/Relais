package fr.gherriy.relais.api.securite;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import fr.gherriy.relais.api.securite.dto.ConnexionRequest;
import fr.gherriy.relais.api.securite.dto.ConnexionResponse;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/auth")
public class ConnexionController {

    private final ConnexionService connexionService;

    public ConnexionController(ConnexionService connexionService) {
        this.connexionService = connexionService;
    }

    @PostMapping("/connexion")
    public ConnexionResponse connecter(@Valid @RequestBody ConnexionRequest demande) {
        return connexionService.connecter(demande);
    }
}
