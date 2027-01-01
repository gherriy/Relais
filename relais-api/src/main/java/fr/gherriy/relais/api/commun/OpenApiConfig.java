package fr.gherriy.relais.api.commun;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

/** Contrat OpenAPI de l'API publique, servi sur /v3/api-docs et affiché par Swagger UI sur /swagger-ui.html. */
@Configuration
public class OpenApiConfig {

    static final String CLE_API = "cleApi";

    @Bean
    OpenAPI contratRelais() {
        return new OpenAPI()
                .info(new Info()
                        .title("API Relais")
                        .version("v1")
                        .description("""
                                Envoi de notifications par email. Chaque appel est authentifié par une clé d'API \
                                (rl_live_... ou rl_test_...), créée dans le tableau de bord et envoyée dans l'en-tête \
                                Authorization: Bearer <clé>."""))
                .components(new Components().addSecuritySchemes(CLE_API, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .description("Clé d'API complète, affichée une seule fois à sa création")))
                .addSecurityItem(new SecurityRequirement().addList(CLE_API));
    }
}
