package org.visions.ems.dto;

import org.visions.ems.entity.NotificationType;

import java.time.Instant;
import java.util.Map;

public final class ActivityDtos {
    private ActivityDtos() {}

    public record NotificationResponse(
            String id,
            String title,
            String message,
            NotificationType type,
            boolean read,
            Instant createdAt
    ) {}

    public record ActivityLogResponse(
            String id,
            String actorEmail,
            String actorRole,
            String action,
            String entityType,
            String entityId,
            String summary,
            Map<String, Object> metadata,
            Instant createdAt
    ) {}
}
