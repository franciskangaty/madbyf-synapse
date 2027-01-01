package com.madbyf.synapse.axon.endpoint;

import com.madbyf.synapse.axon.audit.AuditEventsQuery;
import com.madbyf.synapse.axon.audit.AuditPage;
import com.madbyf.synapse.axon.audit.history.AuditHistoryPage;
import com.madbyf.synapse.axon.audit.history.AuditHistoryQuery;
import com.madbyf.synapse.shared.security.Policy;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Read-only technical audit endpoints. */
@RestController
@RequestMapping("/api/{version}/audit")
public class AuditController {

    @Autowired(required = false)
    private QueryGateway queryGateway;

    public AuditController() {}

    public AuditController(QueryGateway queryGateway) {
        this.queryGateway = queryGateway;
    }

    // TODO: temporary scope guard; may change. @Policy may be the only guard remaining once policy evaluation exists.
    @GetMapping(path = "/aggregates/{aggregateId}/events", version = "1.0")
    @Policy("audit:read")
    @PreAuthorize("hasAuthority('SCOPE_audit.read')")
    public ResponseEntity<AuditPage> aggregateEvents(
            @PathVariable String aggregateId,
            @RequestParam(defaultValue = "-1") long afterSequence,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        AuditPage result = queryGateway
                .query("audit.events", new AuditEventsQuery(aggregateId, afterSequence, page, size), AuditPage.class)
                .join();
        return ResponseEntity.ok(result);
    }

    // TODO: temporary scope guard; may change. @Policy may be the only guard remaining once policy evaluation exists.
    @GetMapping(path = "/aggregates/{aggregateId}/history", version = "1.0")
    @Policy("audit:read")
    @PreAuthorize("hasAuthority('SCOPE_audit.read')")
    public ResponseEntity<AuditHistoryPage> aggregateHistory(
            @PathVariable String aggregateId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        AuditHistoryPage result = queryGateway
                .query(
                        "audit.history",
                        new AuditHistoryQuery(aggregateId, page, size),
                        AuditHistoryPage.class)
                .join();
        return ResponseEntity.ok(result);
    }
}
