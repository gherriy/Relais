package fr.gherriy.relais.api.cleapi;

import java.time.Instant;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AuthentificationCleApiService {

    private final CleApiRepository cleApiRepository;
    private final GenerateurCleApi generateurCleApi;

    public AuthentificationCleApiService(CleApiRepository cleApiRepository, GenerateurCleApi generateurCleApi) {
        this.cleApiRepository = cleApiRepository;
        this.generateurCleApi = generateurCleApi;
    }

    @Transactional
    public Optional<CleApiAuthentifiee> authentifier(String valeur) {
        return cleApiRepository.findByHashAndRevoqueeLeIsNull(generateurCleApi.hacher(valeur))
                // 0 ligne modifiée : la clé a été révoquée entre la lecture et la mise à jour.
                .filter(cle -> cleApiRepository.marquerUtilisee(cle.getId(), Instant.now()) == 1)
                .map(cle -> new CleApiAuthentifiee(cle.getId(), cle.getCompte().getId(), cle.getEnvironnement()));
    }
}
