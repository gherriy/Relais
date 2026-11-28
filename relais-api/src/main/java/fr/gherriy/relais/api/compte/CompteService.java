package fr.gherriy.relais.api.compte;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import fr.gherriy.relais.api.compte.dto.CompteResponse;

@Service
@Transactional(readOnly = true)
public class CompteService {

    private final CompteRepository compteRepository;

    public CompteService(CompteRepository compteRepository) {
        this.compteRepository = compteRepository;
    }

    public CompteResponse consulter(UUID compteId) {
        Compte compte = compteRepository.findById(compteId)
                .orElseThrow(CompteIntrouvableException::new);
        return new CompteResponse(compte.getId(), compte.getNomProjet(), compte.getEmail(), compte.getCreeLe());
    }
}
