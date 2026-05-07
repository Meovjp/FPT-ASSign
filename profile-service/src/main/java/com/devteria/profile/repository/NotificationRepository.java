package com.devteria.profile.repository;

import java.awt.print.Pageable;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import com.devteria.profile.entity.Notification;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    List<Notification> findTop20ByRecipientUsernameOrderByCreatedAtDesc(String recipientUsername);

    long countByRecipientUsernameAndReadStatusFalse(String recipientUsername);

    Optional<Notification> findByIdAndRecipientUsername(UUID id, String recipientUsername);

    List<Notification> findByRecipientUsernameAndReadStatusFalseOrderByCreatedAtDesc(String recipientUsername);

}