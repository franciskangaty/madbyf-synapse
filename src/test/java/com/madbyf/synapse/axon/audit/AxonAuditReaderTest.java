package com.madbyf.synapse.axon.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.madbyf.synapse.shared.audit.AuditKeys;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.axonframework.eventhandling.DomainEventMessage;
import org.axonframework.eventhandling.GenericDomainEventMessage;
import org.axonframework.eventsourcing.eventstore.DomainEventStream;
import org.axonframework.eventsourcing.eventstore.EventStore;
import org.junit.jupiter.api.Test;

class AxonAuditReaderTest {

    @Test
    void readsEventsThroughEventStoreAndReturnsKnownMetadataWithoutPayload() {
        EventStore eventStore = mock(EventStore.class);
        Instant timestamp = Instant.parse("2027-01-01T12:00:00Z");
        DomainEventMessage<Object> event0 = new GenericDomainEventMessage<>(
                "Asset",
                "asset-1",
                0L,
                "secret-payload",
                Map.of(
                        AuditKeys.ACTOR_ID, "profile-1",
                        AuditKeys.IP, "203.0.113.5",
                        "unknown", "not-exposed"),
                "AssetCreated",
                timestamp);
        DomainEventMessage<Object> event1 = new GenericDomainEventMessage<>(
                "Asset", "asset-1", 1L, "payload-2", Map.of(AuditKeys.ACTOR_ID, "profile-2"), "AssetUpdated", timestamp);
        DomainEventMessage<Object> event2 = new GenericDomainEventMessage<>(
                "Asset", "asset-1", 2L, "payload-3", Map.of(AuditKeys.ACTOR_ID, "profile-3"), "AssetUpdated", timestamp);
        when(eventStore.readEvents("asset-1", 0L)).thenReturn(DomainEventStream.of(event0, event1, event2));

        AuditPage page = new AxonAuditReader(eventStore).readAggregateEvents("asset-1", -1L, 0, 2);

        assertThat(page.events()).hasSize(2);
        assertThat(page.hasMore()).isTrue();
        assertThat(page.page()).isZero();
        assertThat(page.size()).isEqualTo(2);
        AuditEventView first = page.events().getFirst();
        assertThat(first.eventIdentifier()).isEqualTo(event0.getIdentifier());
        assertThat(first.aggregateIdentifier()).isEqualTo("asset-1");
        assertThat(first.sequenceNumber()).isZero();
        assertThat(first.eventType()).isEqualTo("java.lang.String");
        assertThat(first.timestamp()).isEqualTo(timestamp);
        assertThat(first.metadata())
                .containsEntry(AuditKeys.ACTOR_ID, "profile-1")
                .containsEntry(AuditKeys.IP, "203.0.113.5")
                .doesNotContainKey("unknown");
    }

    @Test
    void capsPageSizeAndSupportsSecondPage() {
        EventStore eventStore = mock(EventStore.class);
        Instant timestamp = Instant.parse("2027-01-01T12:00:00Z");
        List<DomainEventMessage<?>> events = List.of(
                new GenericDomainEventMessage<>("Asset", "asset-1", 0L, "p0", Map.of(), "E", timestamp),
                new GenericDomainEventMessage<>("Asset", "asset-1", 1L, "p1", Map.of(), "E", timestamp),
                new GenericDomainEventMessage<>("Asset", "asset-1", 2L, "p2", Map.of(), "E", timestamp));
        when(eventStore.readEvents("asset-1", 0L)).thenReturn(DomainEventStream.of(events));

        AuditPage page = new AxonAuditReader(eventStore).readAggregateEvents("asset-1", -1L, 1, 2);

        assertThat(page.events()).hasSize(1);
        assertThat(page.events().getFirst().sequenceNumber()).isEqualTo(2L);
        assertThat(page.hasMore()).isFalse();
        assertThat(new AxonAuditReader(eventStore).readAggregateEvents("asset-1", -1L, 0, 999).size())
                .isEqualTo(AxonAuditReader.MAX_PAGE_SIZE);
    }
}
