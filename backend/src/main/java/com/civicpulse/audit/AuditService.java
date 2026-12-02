package com.civicpulse.audit;

import com.civicpulse.security.CivicUserPrincipal;
import org.springframework.stereotype.Service;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    public void record(CivicUserPrincipal actor, String action, String entityType, Object entityId, String details) {
        AuditLog log = new AuditLog();
        if (actor != null) {
            log.setActorId(actor.getId());
            log.setActorEmail(actor.getEmail());
            log.setActorRole(actor.getRole().name());
        }
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId != null ? String.valueOf(entityId) : null);
        log.setDetails(details != null && details.length() > 950 ? details.substring(0, 950) : details);
        auditLogRepository.save(log);
    }
}
