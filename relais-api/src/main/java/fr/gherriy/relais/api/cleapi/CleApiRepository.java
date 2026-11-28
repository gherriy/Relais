package fr.gherriy.relais.api.cleapi;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;


public interface CleApiRepository extends JpaRepository<CleApi, UUID> {
    Page<CleApi> findByCompteIdOrderByCreeLeDesc(UUID compteId, Pageable pageable);

    Optional<CleApi> findByIdAndCompteId(UUID id, UUID compteId);
}
