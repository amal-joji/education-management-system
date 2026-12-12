package org.visions.ems.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.visions.ems.dto.ActivityDtos.ActivityLogResponse;
import org.visions.ems.dto.PagedResponse;
import org.visions.ems.entity.ActivityLog;
import org.visions.ems.repository.ActivityLogRepository;
import org.visions.ems.security.AccessScopeService;
import org.visions.ems.security.UserPrincipal;

import java.util.Map;

@Service
public class ActivityLogService {

    private final ActivityLogRepository activityLogRepository;
    private final AccessScopeService accessScopeService;

    public ActivityLogService(ActivityLogRepository activityLogRepository, AccessScopeService accessScopeService) {
        this.activityLogRepository = activityLogRepository;
        this.accessScopeService = accessScopeService;
    }

    public void record(String actorUserId, String actorEmail, String actorRole,
                       String action, String entityType, String entityId,
                       String summary, Map<String, Object> metadata) {
        ActivityLog logEntry = new ActivityLog();
        logEntry.setActorUserId(actorUserId);
        logEntry.setActorEmail(actorEmail);
        logEntry.setActorRole(actorRole);
        logEntry.setAction(action);
        logEntry.setEntityType(entityType);
        logEntry.setEntityId(entityId);
        logEntry.setSummary(summary);
        logEntry.setMetadata(metadata);
        activityLogRepository.save(logEntry);
    }

    public void recordCurrentActor(String action, String entityType, String entityId,
                                   String summary, Map<String, Object> metadata) {
        UserPrincipal actor = accessScopeService.currentPrincipal();
        record(actor.getId(), actor.getEmail(), actor.getRole().name(),
                action, entityType, entityId, summary, metadata);
    }

    public PagedResponse<ActivityLogResponse> getRecentLogs(int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(50, Math.max(1, size)));
        Page<ActivityLog> logs;
        if (accessScopeService.isAdmin()) {
            logs = activityLogRepository.findAllByOrderByCreatedAtDesc(pageable);
        } else {
            UserPrincipal actor = accessScopeService.currentPrincipal();
            logs = activityLogRepository.findByActorUserIdOrderByCreatedAtDesc(actor.getId(), pageable);
        }
        return PagedResponse.from(logs.map(this::toResponse));
    }

    private ActivityLogResponse toResponse(ActivityLog log) {
        return new ActivityLogResponse(
                log.getId(),
                log.getActorEmail(),
                log.getActorRole(),
                log.getAction(),
                log.getEntityType(),
                log.getEntityId(),
                log.getSummary(),
                log.getMetadata(),
                log.getCreatedAt()
        );
    }
}
