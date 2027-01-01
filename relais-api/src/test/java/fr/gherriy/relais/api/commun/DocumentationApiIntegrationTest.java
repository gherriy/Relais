package fr.gherriy.relais.api.commun;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import fr.gherriy.relais.api.TestcontainersConfiguration;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class DocumentationApiIntegrationTest {

    @Autowired
    private MockMvcTester mvc;

    @Test
    void doitServirLeContratDeLApiPubliqueSansAuthentification() {
        MvcTestResult contrat = mvc.get().uri("/v3/api-docs").exchange();

        assertThat(contrat).hasStatus(HttpStatus.OK);
        assertThat(contrat).bodyJson().extractingPath("$.info.title").isEqualTo("API Relais");
        assertThat(contrat).bodyJson().hasPath("$.paths['/v1/notifications'].post");
        assertThat(contrat).bodyJson().hasPath("$.paths['/v1/notifications/{id}'].get");
        assertThat(contrat).bodyJson().extractingPath("$.components.securitySchemes.cleApi.scheme")
                .isEqualTo("bearer");
    }

    @Test
    void neDoitPasDecrireLesRoutesDuTableauDeBordNiDeLAuthentification() {
        MvcTestResult contrat = mvc.get().uri("/v3/api-docs").exchange();

        assertThat(contrat).bodyJson().doesNotHavePath("$.paths['/dashboard/notifications']");
        assertThat(contrat).bodyJson().doesNotHavePath("$.paths['/auth/connexion']");
    }

    @Test
    void doitServirSwaggerUiSansAuthentification() {
        assertThat(mvc.get().uri("/swagger-ui/index.html").exchange()).hasStatus(HttpStatus.OK);
    }

    @Test
    void doitRefuserUneEcritureSurLesCheminsDeDocumentation() {
        assertThat(mvc.post().uri("/v3/api-docs").exchange()).hasStatus(HttpStatus.UNAUTHORIZED);
    }
}
