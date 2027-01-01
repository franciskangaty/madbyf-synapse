package com.madbyf.synapse.axon.audit.history;

import java.util.List;

/** Page of audit history entries for one aggregate. */
public record AuditHistoryPage(List<AuditHistoryView> entries, int page, int size, long totalElements) {}
