package com.madbyf.synapse.axon.audit.history;

import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.AllowReplay;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.EventMessage;
import org.axonframework.eventhandling.ResetHandler;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Component;

/** Records every domain event's audit metadata in the owner-directed audit_history read model. */
@Component
@ProcessingGroup("audit-history")
@AllowReplay
public class AuditHistoryProjection {

    private final AuditHistoryRepository repository;

    public AuditHistoryProjection(AuditHistoryRepository repository) {
        this.repository = repository;
    }

    @EventHandler
    @CacheEvict(cacheNames = "auditHistory", allEntries = true)
    public void on(EventMessage<?> event) {
        if (repository.existsByEventIdentifier(event.getIdentifier())) {
            return;
        }
        repository.save(AuditHistoryEntity.from(event));
    }

    @ResetHandler
    @CacheEvict(cacheNames = "auditHistory", allEntries = true)
    public void reset() {
        repository.deleteAllInBatch();
    }
}
