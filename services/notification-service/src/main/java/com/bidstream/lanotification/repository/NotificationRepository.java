package com.bidstream.lanotification.repository;

import com.bidstream.lanotification.model.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findByUsernameOrderByCreatedAtDesc(String username);

    long countByUsernameAndReadFalse(String username);

    @Modifying
    @Query("UPDATE Notification n SET n.read = true WHERE n.username = :username AND n.read = false")
    int markAllReadForUser(String username);

    boolean existsBySourceEventId(String sourceEventId);
}
