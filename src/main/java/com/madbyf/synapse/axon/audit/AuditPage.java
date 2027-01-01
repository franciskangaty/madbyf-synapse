package com.madbyf.synapse.axon.audit;

import java.util.List;

/** Page of audit events for one aggregate. */
public record AuditPage(List<AuditEventView> events, int page, int size, boolean hasMore) {}
