package org.visions.ems.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.visions.ems.entity.Notification;

import java.util.List;

public interface NotificationRepository extends MongoRepository<Notification, String> {
    Page<Notification> findByRecipientUserIdOrTargetRoleOrderByCreatedAtDesc(String recipientUserId, String targetRole, Pageable pageable);
    List<Notification> findByRecipientUserIdAndReadFalse(String recipientUserId);
    List<Notification> findByTargetRoleAndReadFalse(String targetRole);
}
