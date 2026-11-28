package fr.gherriy.relais.api.cleapi;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import fr.gherriy.relais.api.cleapi.dto.CleApiResponse;
import fr.gherriy.relais.api.cleapi.dto.CleCreeeResponse;
import fr.gherriy.relais.api.cleapi.dto.CreationCleRequest;
import fr.gherriy.relais.api.commun.dto.PageResponse;
import fr.gherriy.relais.api.compte.Compte;
import fr.gherriy.relais.api.compte.CompteRepository;
@ExtendWith(MockitoExtension.class)
class CleApiServiceTest {

    private static final CleGeneree CLE_LIVE = new CleGeneree("rl_live_abcdefSECRET", "rl_live_abcdef", "hash-sha256");

    @Mock
    private CleApiRepository cleApiRepository;

    @Mock
    private CompteRepository compteRepository;

    @Mock
    private GenerateurCleApi generateurCleApi;

    @InjectMocks
    private CleApiService service;

    private final Compte compte = new Compte("Mon projet", "dev@exemple.fr", "hash-bcrypt");

    @Test
    void doitCreerUneCleDeProductionEtRenvoyerSaValeurUneSeuleFois() {
        when(compteRepository.getReferenceById(compte.getId())).thenReturn(compte);
        when(generateurCleApi.generer(Environnement.LIVE)).thenReturn(CLE_LIVE);
        when(cleApiRepository.save(any(CleApi.class))).thenAnswer(appel -> appel.getArgument(0));

        CleCreeeResponse reponse = service.creer(compte.getId(), new CreationCleRequest(" Site web ", Environnement.LIVE));

        assertThat(reponse.cle()).isEqualTo("rl_live_abcdefSECRET");
        assertThat(reponse.nom()).isEqualTo("Site web");
        assertThat(reponse.environnement()).isEqualTo(Environnement.LIVE);
        assertThat(reponse.prefixe()).isEqualTo("rl_live_abcdef");
    }

    @Test
    void doitStockerSeulementLePrefixeEtLeHashDeLaCle() {
        when(compteRepository.getReferenceById(compte.getId())).thenReturn(compte);
        when(generateurCleApi.generer(Environnement.LIVE)).thenReturn(CLE_LIVE);
        when(cleApiRepository.save(any(CleApi.class))).thenAnswer(appel -> appel.getArgument(0));

        service.creer(compte.getId(), new CreationCleRequest("Site web", Environnement.LIVE));

        ArgumentCaptor<CleApi> enregistree = ArgumentCaptor.forClass(CleApi.class);
        verify(cleApiRepository).save(enregistree.capture());
        assertThat(enregistree.getValue().getPrefixe()).isEqualTo("rl_live_abcdef");
        assertThat(enregistree.getValue().getHash()).isEqualTo("hash-sha256");
        assertThat(enregistree.getValue().getCompte()).isSameAs(compte);
    }

    @Test
    void doitListerLesClesDuCompteSansLeurValeur() {
        CleApi cle = new CleApi(compte, "Site web", Environnement.TEST, "rl_test_abcdef", "hash");
        Pageable pageable = PageRequest.of(0, 20);
        when(cleApiRepository.findByCompteIdOrderByCreeLeDesc(compte.getId(), pageable))
                .thenReturn(new PageImpl<>(List.of(cle), pageable, 1));

        PageResponse<CleApiResponse> page = service.lister(compte.getId(), pageable);

        assertThat(page.totalElements()).isEqualTo(1);
        assertThat(page.contenu()).singleElement().satisfies(element -> {
            assertThat(element.nom()).isEqualTo("Site web");
            assertThat(element.prefixe()).isEqualTo("rl_test_abcdef");
            assertThat(element.derniereUtilisationLe()).isNull();
        });
    }
    @Test
    void doitIgnorerLeTriDemandeParLeClient() {
        when(cleApiRepository.findByCompteIdOrderByCreeLeDesc(eq(compte.getId()), any()))
            .thenReturn(new PageImpl<>(List.of()));

        service.lister(compte.getId(), PageRequest.of(1, 10, Sort.by("nimportequoi")));

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(cleApiRepository).findByCompteIdOrderByCreeLeDesc(eq(compte.getId()), pageable.capture());
        assertThat(pageable.getValue().getSort().isUnsorted()).isTrue();
        assertThat(pageable.getValue().getPageNumber()).isEqualTo(1);
        assertThat(pageable.getValue().getPageSize()).isEqualTo(10);
    }
    @Test
    void doitRevoquerUneCleDuCompte() {
        CleApi cle = new CleApi(compte, "Site web", Environnement.TEST, "rl_test_abcdef", "hash");
        when(cleApiRepository.findByIdAndCompteId(cle.getId(), compte.getId())).thenReturn(Optional.of(cle));

        service.revoquer(compte.getId(), cle.getId());

        assertThat(cle.getRevoqueeLe()).isNotNull();
    }

    @Test
    void doitRefuserDeRevoquerLaCleDUnAutreCompte() {
        UUID cleDUnAutre = UUID.randomUUID();
        when(cleApiRepository.findByIdAndCompteId(cleDUnAutre, compte.getId())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.revoquer(compte.getId(), cleDUnAutre))
                .isInstanceOf(CleApiIntrouvableException.class);
    }
}
