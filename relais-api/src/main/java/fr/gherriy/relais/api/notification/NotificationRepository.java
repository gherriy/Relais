package fr.gherriy.relais.api.notification;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotificationRepository extends JpaRepository<Notification, UUID>,
        JpaSpecificationExecutor<Notification> {

    Optional<Notification> findByIdAndCompteId(UUID id, UUID compteId);

    /** Le détail d'un envoi : la notification, sa clé d'API et ses tentatives, en une seule requête SQL. */
    @Query("""
            select n from Notification n
            join fetch n.cleApi
            left join fetch n.tentatives
            where n.id = :id and n.compte.id = :compteId
            """)
    Optional<Notification> findDetailByIdAndCompteId(@Param("id") UUID id, @Param("compteId") UUID compteId);

    /** Nombre d'envois du compte par statut depuis un instant donné, calculé par la base en une requête. */
    @Query("""
            select new fr.gherriy.relais.api.notification.NombreParStatut(n.statut, count(n))
            from Notification n
            where n.compte.id = :compteId and n.creeLe >= :depuis
            group by n.statut
            """)
    List<NombreParStatut> compterParStatut(@Param("compteId") UUID compteId, @Param("depuis") Instant depuis);
}
