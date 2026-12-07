package fr.gherriy.relais.api.notification;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TentativeRepository extends JpaRepository<Tentative, UUID> {

    boolean existsByNotificationIdAndNumero(UUID notificationId, short numero);
}
