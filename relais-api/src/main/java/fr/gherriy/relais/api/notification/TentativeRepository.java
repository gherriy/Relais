package fr.gherriy.relais.api.notification;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TentativeRepository extends JpaRepository<Tentative, UUID> {

    boolean existsByNotificationIdAndNumero(UUID notificationId, short numero);

    /** Le plus grand numéro de tentative de la notification, vide si elle n'en a aucune. */
    @Query("select max(t.numero) from Tentative t where t.notification.id = :notificationId")
    Optional<Short> dernierNumero(@Param("notificationId") UUID notificationId);
}
