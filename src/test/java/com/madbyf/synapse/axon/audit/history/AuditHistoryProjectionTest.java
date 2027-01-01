package com.madbyf.synapse.axon.audit.history;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.madbyf.synapse.shared.audit.AuditKeys;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.axonframework.eventhandling.GenericDomainEventMessage;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class AuditHistoryProjectionTest {

    @Test
    void mapsEventMetadataAndSkipsDuplicateEventId() {
        AuditHistoryRepository repository = mock(AuditHistoryRepository.class);
        var projection = new AuditHistoryProjection(repository);
        Instant timestamp = Instant.parse("2027-01-01T12:00:00Z");
        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put(AuditKeys.META_VERSION_KEY, 1);
        metadata.put(AuditKeys.SERVICE, "asset");
        metadata.put(AuditKeys.APP_VERSION, "1.0.0");
        metadata.put(AuditKeys.CHANNEL, "API");
        metadata.put(AuditKeys.ACTOR_TYPE, "USER");
        metadata.put(AuditKeys.ACTOR_ID, "profile-1");
        metadata.put(AuditKeys.USER_ID, "profile-1");
        metadata.put(AuditKeys.ACCOUNT_ID, "account-1");
        metadata.put(AuditKeys.TENANT_ID, "tenant-1");
        metadata.put(AuditKeys.INITIATOR_ID, "profile-1");
        metadata.put(AuditKeys.REQUEST_ID, "request-1");
        metadata.put(AuditKeys.REQUEST_TIME, "2027-01-01T11:59:59Z");
        metadata.put(AuditKeys.TRACE_ID, "trace-1");
        metadata.put(AuditKeys.IP, "203.0.113.5");
        metadata.put("unknown", "not-stored");
        var event = new GenericDomainEventMessage<>(
                "Asset",
                "asset-1",
                0L,
                "payload",
                metadata,
                "AssetCreated",
                timestamp);
        when(repository.existsByEventIdentifier(event.getIdentifier())).thenReturn(false);

        projection.on(event);

        ArgumentCaptor<AuditHistoryEntity> captor = ArgumentCaptor.forClass(AuditHistoryEntity.class);
        verify(repository).save(captor.capture());
        AuditHistoryEntity entity = captor.getValue();
        assertThat(entity.getEventIdentifier()).isEqualTo(event.getIdentifier());
        assertThat(entity.getAggregateIdentifier()).isEqualTo("asset-1");
        assertThat(entity.getSequenceNumber()).isZero();
        assertThat(entity.getEventType()).isEqualTo("java.lang.String");
        assertThat(entity.getEventTimestamp()).isEqualTo(timestamp);
        assertThat(entity.getActorId()).isEqualTo("profile-1");
        assertThat(entity.getAccountId()).isEqualTo("account-1");
        assertThat(entity.getTenantId()).isEqualTo("tenant-1");
        assertThat(entity.getIp()).isEqualTo("203.0.113.5");
        assertThat(entity.getTraceId()).isEqualTo("trace-1");
        assertThat(entity.getRequestId()).isEqualTo("request-1");

        when(repository.existsByEventIdentifier(event.getIdentifier())).thenReturn(true);
        projection.on(event);
        verify(repository).save(captor.getValue());
        verify(repository, never()).deleteAllInBatch();
    }

    @Test
    void resetDeletesHistoryForRebuild() {
        AuditHistoryRepository repository = mock(AuditHistoryRepository.class);
        new AuditHistoryProjection(repository).reset();
        verify(repository).deleteAllInBatch();
    }
}
