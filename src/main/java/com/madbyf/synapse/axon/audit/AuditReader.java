package com.madbyf.synapse.axon.audit;

/** Reads one aggregate's technical audit events through Axon APIs only. */
public interface AuditReader {
    AuditPage readAggregateEvents(String aggregateIdentifier, long afterSequence, int page, int size);
}
