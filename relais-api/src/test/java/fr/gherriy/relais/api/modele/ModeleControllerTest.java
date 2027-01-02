package fr.gherriy.relais.api.modele;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import fr.gherriy.relais.api.modele.dto.ModeleResponse;
import fr.gherriy.relais.api.notification.Canal;
import fr.gherriy.relais.api.securite.SecurityConfig;

@WebMvcTest(ModeleController.class)
@Import(SecurityConfig.class)
class ModeleControllerTest {

    private static final String MODELE_VALIDE = """
            {"nom": "Bienvenue", "code": "bienvenue", "canal": "EMAIL",
             "objet": "Bienvenue {{prenom}}", "message": "Merci {{prenom}} !"}
            """;

    private final UUID compteId = UUID.randomUUID();
    private final UUID modeleId = UUID.randomUUID();
    private final ModeleResponse reponse = new ModeleResponse(modeleId, "Bienvenue", "bienvenue", Canal.EMAIL,
            "Bienvenue {{prenom}}", "Merci {{prenom}} !", List.of("prenom"), Instant.now(), Instant.now());

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private ModeleService modeleService;

    @Test
    void doitCreerLeModeleAvecUn201() {
        when(modeleService.creer(eq(compteId), any())).thenReturn(reponse);

        MvcTestResult resultat = mvc.post().uri("/dashboard/modeles").with(connecte())
                .contentType(MediaType.APPLICATION_JSON).content(MODELE_VALIDE).exchange();

        assertThat(resultat).hasStatus(HttpStatus.CREATED);
        assertThat(resultat).bodyJson().extractingPath("$.variables[0]").isEqualTo("prenom");
    }

    @Test
    void doitRefuserUnCodeAvecDesMajusculesOuDesEspaces() {
        MvcTestResult resultat = mvc.post().uri("/dashboard/modeles").with(connecte())
                .contentType(MediaType.APPLICATION_JSON)
                .content(MODELE_VALIDE.replace("\"bienvenue\"", "\"Mon Modèle\""))
                .exchange();

        assertThat(resultat).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(resultat).bodyJson().extractingPath("$.erreurs.code").asString().startsWith("Le code ne contient");
        verifyNoInteractions(modeleService);
    }

    @Test
    void doitRenvoyer409QuandLeCodeEstDejaPris() {
        when(modeleService.creer(eq(compteId), any())).thenThrow(new CodeModeleDejaUtiliseException("bienvenue"));

        MvcTestResult resultat = mvc.post().uri("/dashboard/modeles").with(connecte())
                .contentType(MediaType.APPLICATION_JSON).content(MODELE_VALIDE).exchange();

        assertThat(resultat).hasStatus(HttpStatus.CONFLICT);
        assertThat(resultat).bodyJson().extractingPath("$.title").isEqualTo("Code déjà utilisé");
    }

    @Test
    void doitModifierLeModele() {
        when(modeleService.modifier(eq(compteId), eq(modeleId), any())).thenReturn(reponse);

        MvcTestResult resultat = mvc.put().uri("/dashboard/modeles/{id}", modeleId).with(connecte())
                .contentType(MediaType.APPLICATION_JSON).content(MODELE_VALIDE).exchange();

        assertThat(resultat).hasStatus(HttpStatus.OK);
        assertThat(resultat).bodyJson().extractingPath("$.code").isEqualTo("bienvenue");
    }

    @Test
    void doitSupprimerLeModeleAvecUn204() {
        MvcTestResult resultat = mvc.delete().uri("/dashboard/modeles/{id}", modeleId).with(connecte()).exchange();

        assertThat(resultat).hasStatus(HttpStatus.NO_CONTENT);
    }

    @Test
    void doitRenvoyer404PourUnModeleInconnuOuDUnAutreCompte() {
        doThrow(new ModeleIntrouvableException()).when(modeleService).supprimer(compteId, modeleId);

        MvcTestResult resultat = mvc.delete().uri("/dashboard/modeles/{id}", modeleId).with(connecte()).exchange();

        assertThat(resultat).hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void doitRenvoyer401SansJeton() {
        MvcTestResult resultat = mvc.get().uri("/dashboard/modeles").exchange();

        assertThat(resultat).hasStatus(HttpStatus.UNAUTHORIZED);
        verifyNoInteractions(modeleService);
    }

    private RequestPostProcessor connecte() {
        return jwt().jwt(jeton -> jeton.subject(compteId.toString()));
    }
}
