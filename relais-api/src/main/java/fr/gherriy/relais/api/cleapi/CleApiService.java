package fr.gherriy.relais.api.cleapi;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import fr.gherriy.relais.api.cleapi.dto.CleApiResponse;
import fr.gherriy.relais.api.cleapi.dto.CleCreeeResponse;
import fr.gherriy.relais.api.cleapi.dto.CreationCleRequest;
import fr.gherriy.relais.api.commun.dto.PageResponse;
import fr.gherriy.relais.api.compte.Compte;
import fr.gherriy.relais.api.compte.CompteRepository;

@Service
@Transactional(readOnly = true)
public class CleApiService {

    private static final Logger log = LoggerFactory.getLogger(CleApiService.class);

    private final CleApiRepository cleApiRepository;
    private final CompteRepository compteRepository;
    private final GenerateurCleApi generateurCleApi;

    public CleApiService(CleApiRepository cleApiRepository, CompteRepository compteRepository,
            GenerateurCleApi generateurCleApi) {
        this.cleApiRepository = cleApiRepository;
        this.compteRepository = compteRepository;
        this.generateurCleApi = generateurCleApi;
    }

    @Transactional
    public CleCreeeResponse creer(UUID compteId, CreationCleRequest demande) {
        Compte compte = compteRepository.getReferenceById(compteId);
        CleGeneree generee = generateurCleApi.generer(demande.environnement());
        CleApi cle = cleApiRepository.save(new CleApi(compte, demande.nom().trim(), demande.environnement(),
                generee.prefixe(), generee.hash()));

        log.info("Clé d'API créée : compteId={}, cleId={}, prefixe={}", compteId, cle.getId(), cle.getPrefixe());
        return new CleCreeeResponse(cle.getId(), cle.getNom(), cle.getEnvironnement(), cle.getPrefixe(),
                generee.valeur(), cle.getCreeLe());
    }

    public PageResponse<CleApiResponse> lister(UUID compteId, Pageable pageable) {
        // Le tri est imposé par la requête (plus récentes d'abord) : un tri demandé par le client est ignoré.
        Pageable sansTri = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize());
        return PageResponse.depuis(cleApiRepository.findByCompteIdOrderByCreeLeDesc(compteId, sansTri),
                CleApiResponse::depuis);
    }

    @Transactional
    public void revoquer(UUID compteId, UUID cleId) {
        CleApi cle = cleApiRepository.findByIdAndCompteId(cleId, compteId)
                .orElseThrow(CleApiIntrouvableException::new);
        cle.revoquer();
        log.info("Clé d'API révoquée : compteId={}, cleId={}", compteId, cleId);
    }
}
