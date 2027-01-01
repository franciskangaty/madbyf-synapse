package com.madbyf.synapse.axon.audit;

import com.madbyf.synapse.axon.audit.history.AuditHistoryPage;
import com.madbyf.synapse.axon.audit.history.AuditHistoryQuery;
import com.madbyf.synapse.axon.audit.history.AuditHistoryQueryService;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Component;

/** Serves audit queries through Axon's query bus. */
@Component
public class AuditQueryHandler {

    private final AuditReader auditReader;
    private final AuditHistoryQueryService historyQueryService;

    public AuditQueryHandler(AuditReader auditReader, AuditHistoryQueryService historyQueryService) {
        this.auditReader = auditReader;
        this.historyQueryService = historyQueryService;
    }

    @QueryHandler(queryName = "audit.events")
    public AuditPage handle(AuditEventsQuery query) {
        return auditReader.readAggregateEvents(
                query.aggregateIdentifier(), query.afterSequence(), query.page(), query.size());
    }

    @QueryHandler(queryName = "audit.history")
    public AuditHistoryPage handle(AuditHistoryQuery query) {
        return historyQueryService.historyForAggregate(
                query.aggregateIdentifier(), query.page(), query.size());
    }
}
