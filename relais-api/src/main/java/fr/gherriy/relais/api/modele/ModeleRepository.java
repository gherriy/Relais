package fr.gherriy.relais.api.modele;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ModeleRepository extends JpaRepository<Modele, UUID> {

    Page<Modele> findByCompteIdOrderByNomAsc(UUID compteId, Pageable pageable);

    Optional<Modele> findByIdAndCompteId(UUID id, UUID compteId);

    Optional<Modele> findByCompteIdAndCode(UUID compteId, String code);

    boolean existsByCompteIdAndCode(UUID compteId, String code);

    boolean existsByCompteIdAndCodeAndIdNot(UUID compteId, String code, UUID id);
}
