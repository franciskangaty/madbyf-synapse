package com.madbyf.synapse.shared.audit;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/** Immutable audit context built once per request or explicit system dispatch. */
public record AuditContext(
        int metaVersion,
        String service,
        String appVersion,
        AuditChannel channel,
        ActorType actorType,
        String actorId,
        String userId,
        String tenantId,
        String accountId,
        String source,
        String initiatorId,
        String requestId,
        Instant requestTime,
        String traceId,
        String ip,
        String userAgent,
        String clientId,
        String sessionId,
        String deviceId,
        String scopeType,
        String scopeId,
        String policyId,
        String policyDecisionId) {

    public Map<String, Object> toMetadata() {
        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put(AuditKeys.META_VERSION_KEY, metaVersion);
        putIfPresent(metadata, AuditKeys.SERVICE, service);
        putIfPresent(metadata, AuditKeys.APP_VERSION, appVersion);
        putIfPresent(metadata, AuditKeys.CHANNEL, channel == null ? null : channel.name());
        putIfPresent(metadata, AuditKeys.ACTOR_TYPE, actorType == null ? null : actorType.name());
        putIfPresent(metadata, AuditKeys.ACTOR_ID, actorId);
        putIfPresent(metadata, AuditKeys.USER_ID, userId);
        putIfPresent(metadata, AuditKeys.TENANT_ID, tenantId);
        putIfPresent(metadata, AuditKeys.ACCOUNT_ID, accountId);
        putIfPresent(metadata, AuditKeys.SOURCE, source);
        putIfPresent(metadata, AuditKeys.INITIATOR_ID, initiatorId);
        putIfPresent(metadata, AuditKeys.REQUEST_ID, requestId);
        putIfPresent(metadata, AuditKeys.REQUEST_TIME, requestTime == null ? null : requestTime.toString());
        putIfPresent(metadata, AuditKeys.TRACE_ID, traceId);
        putIfPresent(metadata, AuditKeys.IP, ip);
        putIfPresent(metadata, AuditKeys.USER_AGENT, userAgent);
        putIfPresent(metadata, AuditKeys.CLIENT_ID, clientId);
        putIfPresent(metadata, AuditKeys.SESSION_ID, sessionId);
        putIfPresent(metadata, AuditKeys.DEVICE_ID, deviceId);
        putIfPresent(metadata, AuditKeys.SCOPE_TYPE, scopeType);
        putIfPresent(metadata, AuditKeys.SCOPE_ID, scopeId);
        putIfPresent(metadata, AuditKeys.POLICY_ID, policyId);
        putIfPresent(metadata, AuditKeys.POLICY_DECISION_ID, policyDecisionId);
        return metadata;
    }

    private static void putIfPresent(Map<String, Object> target, String key, String value) {
        if (value != null && !value.isBlank()) {
            target.put(key, value);
        }
    }
}
