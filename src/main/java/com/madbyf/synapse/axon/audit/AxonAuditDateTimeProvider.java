package com.madbyf.synapse.axon.audit;

import com.madbyf.synapse.shared.audit.AuditKeys;
import java.time.Instant;
import java.time.temporal.TemporalAccessor;
import java.util.Optional;
import org.axonframework.eventhandling.EventMessage;
import org.axonframework.messaging.unitofwork.CurrentUnitOfWork;
import org.springframework.data.auditing.DateTimeProvider;
import org.springframework.stereotype.Component;

/** Supplies created/modified timestamps from the current Axon event timestamp or command request time. */
@Component("axonAuditDateTimeProvider")
public class AxonAuditDateTimeProvider implements DateTimeProvider {

    @Override
    public Optional<TemporalAccessor> getNow() {
        if (!CurrentUnitOfWork.isStarted()) {
            return Optional.empty();
        }
        var message = CurrentUnitOfWork.get().getMessage();
        if (message instanceof EventMessage<?> event) {
            return Optional.of(event.getTimestamp());
        }
        Object requestTime = message.getMetaData().get(AuditKeys.REQUEST_TIME);
        if (requestTime != null) {
            try {
                return Optional.of(Instant.parse(requestTime.toString()));
            } catch (RuntimeException ignored) {
                return Optional.empty();
            }
        }
        return Optional.empty();
    }
}
