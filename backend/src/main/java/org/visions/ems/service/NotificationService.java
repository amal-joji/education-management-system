package org.visions.ems.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.visions.ems.dto.ActivityDtos.NotificationResponse;
import org.visions.ems.dto.PagedResponse;
import org.visions.ems.entity.Notification;
import org.visions.ems.entity.NotificationType;
import org.visions.ems.exception.ForbiddenOperationException;
import org.visions.ems.exception.ResourceNotFoundException;
import org.visions.ems.repository.NotificationRepository;
import org.visions.ems.security.AccessScopeService;
import org.visions.ems.security.UserPrincipal;

import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final AccessScopeService accessScopeService;

    public NotificationService(NotificationRepository notificationRepository, AccessScopeService accessScopeService) {
        this.notificationRepository = notificationRepository;
        this.accessScopeService = accessScopeService;
    }

    public void notifyUser(String userId, String title, String message, NotificationType type) {
        Notification n = new Notification();
        n.setRecipientUserId(userId);
        n.setTitle(title);
        n.setMessage(message);
        n.setType(type);
        notificationRepository.save(n);
    }

    public void notifyRole(String role, String title, String message, NotificationType type) {
        Notification n = new Notification();
        n.setTargetRole(role);
        n.setTitle(title);
        n.setMessage(message);
        n.setType(type);
        notificationRepository.save(n);
    }

    public PagedResponse<NotificationResponse> getMyNotifications(int page, int size) {
        UserPrincipal principal = accessScopeService.currentPrincipal();
        Page<Notification> results = notificationRepository.findByRecipientUserIdOrTargetRoleOrderByCreatedAtDesc(
                principal.getId(),
                principal.getRole().name(),
                PageRequest.of(Math.max(0, page), Math.min(50, Math.max(1, size)))
        );
        return PagedResponse.from(results.map(this::toResponse));
    }

    public void markAsRead(String id) {
        UserPrincipal principal = accessScopeService.currentPrincipal();
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        boolean isOwner = principal.getId().equals(notification.getRecipientUserId())
                || principal.getRole().name().equals(notification.getTargetRole());
        if (!isOwner) {
            throw new ForbiddenOperationException("Cannot modify another user's notification");
        }
        notification.setRead(true);
        notificationRepository.save(notification);
    }

    public void markAllAsRead() {
        UserPrincipal principal = accessScopeService.currentPrincipal();
        List<Notification> userUnread = notificationRepository.findByRecipientUserIdAndReadFalse(principal.getId());
        userUnread.forEach(n -> n.setRead(true));
        if (!userUnread.isEmpty()) {
            notificationRepository.saveAll(userUnread);
        }
        List<Notification> roleUnread = notificationRepository.findByTargetRoleAndReadFalse(principal.getRole().name());
        roleUnread.forEach(n -> n.setRead(true));
        if (!roleUnread.isEmpty()) {
            notificationRepository.saveAll(roleUnread);
        }
    }

    private NotificationResponse toResponse(Notification n) {
        return new NotificationResponse(n.getId(), n.getTitle(), n.getMessage(), n.getType(), n.isRead(), n.getCreatedAt());
    }
}
