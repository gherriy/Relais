package fr.gherriy.relais.api.cleapi;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;


public interface CleApiRepository extends JpaRepository<CleApi, UUID> {
    Page<CleApi> findByCompteIdOrderByCreeLeDesc(UUID compteId, Pageable pageable);

    Optional<CleApi> findByIdAndCompteId(UUID id, UUID compteId);
    Optional<CleApi> findByHashAndRevoqueeLeIsNull(String hash);
    /**
     * Ne modifie que la date de dernière utilisation, et seulement si la clé est encore active.
     */
    @Modifying
    @Query("update CleApi c set c.derniereUtilisationLe = :maintenant where c.id = :id and c.revoqueeLe is null")
    int marquerUtilisee(@Param("id") UUID id, @Param("maintenant") Instant maintenant);
}
