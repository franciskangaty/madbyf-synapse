package com.madbyf.synapse.axon.audit;

/** Query for one aggregate's events, read through Axon's EventStore API. */
public record AuditEventsQuery(String aggregateIdentifier, long afterSequence, int page, int size) {}
