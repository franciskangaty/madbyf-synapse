package com.madbyf.synapse.axon.audit;

import static org.assertj.core.api.Assertions.assertThat;

import com.madbyf.synapse.shared.audit.AuditKeys;
import java.time.Instant;
import java.util.Map;
import org.axonframework.eventhandling.GenericEventMessage;
import org.axonframework.messaging.unitofwork.DefaultUnitOfWork;
import org.axonframework.messaging.unitofwork.UnitOfWork;
import org.junit.jupiter.api.Test;

class AxonAuditProvidersTest {

    @Test
    void auditorAndDateTimeProviderReadCurrentAxonMessage() {
        Instant eventTime = Instant.parse("2027-01-01T12:00:00Z");
        var event = new GenericEventMessage<>(
                "event-1",
                "payload",
                Map.of(AuditKeys.ACTOR_ID, "profile-1", AuditKeys.REQUEST_ID, "request-1"),
                eventTime);
        UnitOfWork<?> unitOfWork = DefaultUnitOfWork.startAndGet(event);
        try {
            assertThat(new AxonAuditAuditorAware().getCurrentAuditor()).contains("profile-1");
            assertThat(new AxonAuditDateTimeProvider().getNow()).contains(eventTime);
        } finally {
            unitOfWork.commit();
        }
    }
}
