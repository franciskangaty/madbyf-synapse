package com.madbyf.synapse.axon.audit.history;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/** Read-only view of one audit history row. */
public record AuditHistoryView(
        String eventIdentifier,
        String aggregateIdentifier,
        Long sequenceNumber,
        String eventType,
        Instant eventTimestamp,
        Map<String, Object> metadata) {

    public static AuditHistoryView from(AuditHistoryEntity entity) {
        Map<String, Object> metadata = new LinkedHashMap<>();
        put(metadata, "metaVersion", entity.getMetaVersion());
        put(metadata, "service", entity.getService());
        put(metadata, "appVersion", entity.getAppVersion());
        put(metadata, "channel", entity.getChannel());
        put(metadata, "actorType", entity.getActorType());
        put(metadata, "actorId", entity.getActorId());
        put(metadata, "userId", entity.getUserId());
        put(metadata, "tenantId", entity.getTenantId());
        put(metadata, "accountId", entity.getAccountId());
        put(metadata, "source", entity.getSource());
        put(metadata, "initiatorId", entity.getInitiatorId());
        put(metadata, "requestId", entity.getRequestId());
        put(metadata, "requestTime", entity.getRequestTime() == null ? null : entity.getRequestTime().toString());
        put(metadata, "traceId", entity.getTraceId());
        put(metadata, "ip", entity.getIp());
        put(metadata, "userAgent", entity.getUserAgent());
        put(metadata, "clientId", entity.getClientId());
        put(metadata, "sessionId", entity.getSessionId());
        put(metadata, "deviceId", entity.getDeviceId());
        put(metadata, "scopeType", entity.getScopeType());
        put(metadata, "scopeId", entity.getScopeId());
        put(metadata, "policyId", entity.getPolicyId());
        put(metadata, "policyDecisionId", entity.getPolicyDecisionId());
        return new AuditHistoryView(
                entity.getEventIdentifier(),
                entity.getAggregateIdentifier(),
                entity.getSequenceNumber(),
                entity.getEventType(),
                entity.getEventTimestamp(),
                metadata);
    }

    private static void put(Map<String, Object> target, String key, Object value) {
        if (value != null) {
            target.put(key, value);
        }
    }
}
