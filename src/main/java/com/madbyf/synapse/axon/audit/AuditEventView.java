package com.madbyf.synapse.axon.audit;

import com.madbyf.synapse.axon.metadata.AuditMetadataSanitizer;
import java.time.Instant;
import java.util.Map;
import org.axonframework.eventhandling.DomainEventMessage;

/** Read-only view of one aggregate event's technical audit metadata, without payload. */
public record AuditEventView(
        String eventIdentifier,
        String aggregateIdentifier,
        long sequenceNumber,
        String eventType,
        Instant timestamp,
        Map<String, Object> metadata) {

    public static AuditEventView from(DomainEventMessage<?> event) {
        return new AuditEventView(
                event.getIdentifier(),
                event.getAggregateIdentifier(),
                event.getSequenceNumber(),
                event.getPayloadType() == null ? null : event.getPayloadType().getName(),
                event.getTimestamp(),
                AuditMetadataSanitizer.copyKnown(event.getMetaData()));
    }
}
