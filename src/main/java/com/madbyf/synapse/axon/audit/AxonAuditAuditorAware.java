package com.madbyf.synapse.axon.audit;

import com.madbyf.synapse.axon.metadata.AuditContextHolder;
import com.madbyf.synapse.shared.audit.AuditContext;
import com.madbyf.synapse.shared.audit.AuditKeys;
import java.util.Optional;
import org.axonframework.messaging.unitofwork.CurrentUnitOfWork;
import org.springframework.data.domain.AuditorAware;
import org.springframework.stereotype.Component;

/** Supplies {@code created_by}/{@code last_modified_by} from the current Axon message metadata. */
@Component("axonAuditAuditorAware")
public class AxonAuditAuditorAware implements AuditorAware<String> {

    @Override
    public Optional<String> getCurrentAuditor() {
        if (!CurrentUnitOfWork.isStarted()) {
            AuditContext context = AuditContextHolder.get();
            return context == null ? Optional.empty() : Optional.ofNullable(context.actorId());
        }
        Object actorId = CurrentUnitOfWork.get().getMessage().getMetaData().get(AuditKeys.ACTOR_ID);
        if (actorId == null) {
            AuditContext context = AuditContextHolder.get();
            actorId = context == null ? null : context.actorId();
        }
        return actorId == null ? Optional.empty() : Optional.of(actorId.toString());
    }
}
