package com.madbyf.synapse.axon.audit;

import java.util.ArrayList;
import java.util.List;
import org.axonframework.eventhandling.DomainEventMessage;
import org.axonframework.eventsourcing.eventstore.EventStore;
import org.springframework.stereotype.Component;

/** Event-store backed audit reader. Never queries event tables with SQL. */
@Component
public class AxonAuditReader implements AuditReader {

    public static final int DEFAULT_PAGE_SIZE = 50;
    public static final int MAX_PAGE_SIZE = 200;

    private final EventStore eventStore;

    public AxonAuditReader(EventStore eventStore) {
        this.eventStore = eventStore;
    }

    @Override
    public AuditPage readAggregateEvents(String aggregateIdentifier, long afterSequence, int page, int size) {
        if (aggregateIdentifier == null || aggregateIdentifier.isBlank()) {
            throw new IllegalArgumentException("aggregateIdentifier must not be blank");
        }
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size <= 0 ? DEFAULT_PAGE_SIZE : size, 1), MAX_PAGE_SIZE);
        long skip = (long) safePage * safeSize;

        List<DomainEventMessage<?>> events = new ArrayList<>();
        long firstSequence = Math.max(afterSequence + 1, 0);
        eventStore.readEvents(aggregateIdentifier, firstSequence).asStream()
                .filter(event -> event.getSequenceNumber() > afterSequence)
                .skip(skip)
                .limit((long) safeSize + 1)
                .forEach(events::add);
        boolean hasMore = events.size() > safeSize;
        List<AuditEventView> views = events.stream()
                .limit(safeSize)
                .map(AuditEventView::from)
                .toList();
        return new AuditPage(views, safePage, safeSize, hasMore);
    }
}
