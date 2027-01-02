package fr.gherriy.relais.api.modele;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import fr.gherriy.relais.api.commun.dto.PageResponse;
import fr.gherriy.relais.api.compte.CompteRepository;
import fr.gherriy.relais.api.modele.dto.ModeleRequest;
import fr.gherriy.relais.api.modele.dto.ModeleResponse;

@Service
@Transactional(readOnly = true)
public class ModeleService {

    private static final Logger log = LoggerFactory.getLogger(ModeleService.class);
    private static final int OBJET_LONGUEUR_MAX = 255;

    private final ModeleRepository modeleRepository;
    private final CompteRepository compteRepository;

    public ModeleService(ModeleRepository modeleRepository, CompteRepository compteRepository) {
        this.modeleRepository = modeleRepository;
        this.compteRepository = compteRepository;
    }

    @Transactional
    public ModeleResponse creer(UUID compteId, ModeleRequest demande) {
        if (modeleRepository.existsByCompteIdAndCode(compteId, demande.code())) {
            throw new CodeModeleDejaUtiliseException(demande.code());
        }
        Modele modele = modeleRepository.save(new Modele(compteRepository.getReferenceById(compteId),
                demande.nom().trim(), demande.code(), demande.canal(), demande.objet().trim(), demande.message()));
        log.info("Modèle créé : compteId={}, modeleId={}, code={}", compteId, modele.getId(), modele.getCode());
        return ModeleResponse.depuis(modele);
    }

    /** Modèles du compte, triés par nom. */
    public PageResponse<ModeleResponse> lister(UUID compteId, Pageable pageable) {
        // Le tri est imposé par la requête : un tri demandé par le client est ignoré.
        Pageable sansTri = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize());
        return PageResponse.depuis(modeleRepository.findByCompteIdOrderByNomAsc(compteId, sansTri),
                ModeleResponse::depuis);
    }

    public ModeleResponse trouver(UUID compteId, UUID id) {
        return ModeleResponse.depuis(charger(compteId, id));
    }

    @Transactional
    public ModeleResponse modifier(UUID compteId, UUID id, ModeleRequest demande) {
        Modele modele = charger(compteId, id);
        if (modeleRepository.existsByCompteIdAndCodeAndIdNot(compteId, demande.code(), id)) {
            throw new CodeModeleDejaUtiliseException(demande.code());
        }
        modele.modifier(demande.nom().trim(), demande.code(), demande.canal(), demande.objet().trim(),
                demande.message());
        log.info("Modèle modifié : compteId={}, modeleId={}, code={}", compteId, id, modele.getCode());
        return ModeleResponse.depuis(modele);
    }

    @Transactional
    public void supprimer(UUID compteId, UUID id) {
        modeleRepository.delete(charger(compteId, id));
        log.info("Modèle supprimé : compteId={}, modeleId={}", compteId, id);
    }

    /**
     * Remplace les variables du modèle par les valeurs reçues. Toutes les variables manquantes sont
     * signalées en une fois, pour que le développeur corrige son appel du premier coup.
     */
    public ModeleRendu rendre(UUID compteId, String code, Map<String, String> valeurs) {
        Modele modele = modeleRepository.findByCompteIdAndCode(compteId, code)
                .orElseThrow(() -> new ModeleInconnuException(code));
        List<String> manquantes = variablesDe(modele).stream()
                .filter(variable -> valeurs.get(variable) == null)
                .toList();
        if (!manquantes.isEmpty()) {
            throw new VariablesManquantesException(manquantes);
        }
        // Un retour à la ligne venu d'une variable n'a pas sa place dans l'objet d'un email.
        String sujet = Gabarit.rendre(modele.getObjet(), valeurs).replaceAll("[\\r\\n]+", " ").trim();
        if (sujet.length() > OBJET_LONGUEUR_MAX) {
            throw new ObjetTropLongException();
        }
        return new ModeleRendu(sujet, Gabarit.rendre(modele.getMessage(), valeurs));
    }

    /** Variables de l'objet puis du message, sans doublon. */
    public static Set<String> variablesDe(Modele modele) {
        Set<String> variables = new LinkedHashSet<>(Gabarit.variables(modele.getObjet()));
        variables.addAll(Gabarit.variables(modele.getMessage()));
        return variables;
    }

    private Modele charger(UUID compteId, UUID id) {
        return modeleRepository.findByIdAndCompteId(id, compteId).orElseThrow(ModeleIntrouvableException::new);
    }
}
