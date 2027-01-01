package com.madbyf.synapse.axon.audit.history;

import com.madbyf.synapse.axon.metadata.AuditMetadataSanitizer;
import com.madbyf.synapse.shared.audit.AuditKeys;
import com.madbyf.synapse.shared.audit.AuditedEntity;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.axonframework.eventhandling.DomainEventMessage;
import org.axonframework.eventhandling.EventMessage;

/** Owner-directed audit history read model, derived from Axon events and their metadata. */
@jakarta.persistence.Entity
@jakarta.persistence.Table(
        name = "audit_history",
        indexes = {
            @jakarta.persistence.Index(columnList = "aggregate_identifier,sequence_number"),
            @jakarta.persistence.Index(columnList = "trace_id"),
            @jakarta.persistence.Index(columnList = "actor_id"),
            @jakarta.persistence.Index(columnList = "request_id")
        })
public class AuditHistoryEntity extends AuditedEntity {

    @jakarta.persistence.Column(name = "event_identifier", nullable = false, unique = true)
    private String eventIdentifier;

    @jakarta.persistence.Column(name = "aggregate_identifier")
    private String aggregateIdentifier;

    @jakarta.persistence.Column(name = "sequence_number")
    private Long sequenceNumber;

    @jakarta.persistence.Column(name = "event_type")
    private String eventType;

    @jakarta.persistence.Column(name = "event_timestamp", nullable = false)
    private Instant eventTimestamp;

    @jakarta.persistence.Column(name = "meta_version")
    private Integer metaVersion;

    @jakarta.persistence.Column(name = "service")
    private String service;

    @jakarta.persistence.Column(name = "app_version")
    private String appVersion;

    @jakarta.persistence.Column(name = "channel")
    private String channel;

    @jakarta.persistence.Column(name = "actor_type")
    private String actorType;

    @jakarta.persistence.Column(name = "actor_id")
    private String actorId;

    @jakarta.persistence.Column(name = "user_id")
    private String userId;

    @jakarta.persistence.Column(name = "tenant_id")
    private String tenantId;

    @jakarta.persistence.Column(name = "account_id")
    private String accountId;

    @jakarta.persistence.Column(name = "source")
    private String source;

    @jakarta.persistence.Column(name = "initiator_id")
    private String initiatorId;

    @jakarta.persistence.Column(name = "request_id")
    private String requestId;

    @jakarta.persistence.Column(name = "request_time")
    private Instant requestTime;

    @jakarta.persistence.Column(name = "trace_id")
    private String traceId;

    @jakarta.persistence.Column(name = "ip")
    private String ip;

    @jakarta.persistence.Column(name = "user_agent")
    private String userAgent;

    @jakarta.persistence.Column(name = "client_id")
    private String clientId;

    @jakarta.persistence.Column(name = "session_id")
    private String sessionId;

    @jakarta.persistence.Column(name = "device_id")
    private String deviceId;

    @jakarta.persistence.Column(name = "scope_type")
    private String scopeType;

    @jakarta.persistence.Column(name = "scope_id")
    private String scopeId;

    @jakarta.persistence.Column(name = "policy_id")
    private String policyId;

    @jakarta.persistence.Column(name = "policy_decision_id")
    private String policyDecisionId;

    protected AuditHistoryEntity() {}

    public static AuditHistoryEntity from(EventMessage<?> event) {
        Map<String, Object> metadata = AuditMetadataSanitizer.copyKnown(event.getMetaData());
        AuditHistoryEntity entity = new AuditHistoryEntity();
        entity.id = deterministicId(event.getIdentifier());
        entity.eventIdentifier = event.getIdentifier();
        if (event instanceof DomainEventMessage<?> domainEvent) {
            entity.aggregateIdentifier = domainEvent.getAggregateIdentifier();
            entity.sequenceNumber = domainEvent.getSequenceNumber();
        }
        entity.eventType = event.getPayloadType() == null ? null : event.getPayloadType().getName();
        entity.eventTimestamp = event.getTimestamp();
        entity.metaVersion = intValue(metadata.get(AuditKeys.META_VERSION_KEY));
        entity.service = stringValue(metadata.get(AuditKeys.SERVICE));
        entity.appVersion = stringValue(metadata.get(AuditKeys.APP_VERSION));
        entity.channel = stringValue(metadata.get(AuditKeys.CHANNEL));
        entity.actorType = stringValue(metadata.get(AuditKeys.ACTOR_TYPE));
        entity.actorId = stringValue(metadata.get(AuditKeys.ACTOR_ID));
        entity.userId = stringValue(metadata.get(AuditKeys.USER_ID));
        entity.tenantId = stringValue(metadata.get(AuditKeys.TENANT_ID));
        entity.accountId = stringValue(metadata.get(AuditKeys.ACCOUNT_ID));
        entity.source = stringValue(metadata.get(AuditKeys.SOURCE));
        entity.initiatorId = stringValue(metadata.get(AuditKeys.INITIATOR_ID));
        entity.requestId = stringValue(metadata.get(AuditKeys.REQUEST_ID));
        entity.requestTime = instantValue(metadata.get(AuditKeys.REQUEST_TIME));
        entity.traceId = stringValue(metadata.get(AuditKeys.TRACE_ID));
        entity.ip = stringValue(metadata.get(AuditKeys.IP));
        entity.userAgent = stringValue(metadata.get(AuditKeys.USER_AGENT));
        entity.clientId = stringValue(metadata.get(AuditKeys.CLIENT_ID));
        entity.sessionId = stringValue(metadata.get(AuditKeys.SESSION_ID));
        entity.deviceId = stringValue(metadata.get(AuditKeys.DEVICE_ID));
        entity.scopeType = stringValue(metadata.get(AuditKeys.SCOPE_TYPE));
        entity.scopeId = stringValue(metadata.get(AuditKeys.SCOPE_ID));
        entity.policyId = stringValue(metadata.get(AuditKeys.POLICY_ID));
        entity.policyDecisionId = stringValue(metadata.get(AuditKeys.POLICY_DECISION_ID));
        return entity;
    }

    private static UUID deterministicId(String eventIdentifier) {
        return UUID.nameUUIDFromBytes(eventIdentifier.getBytes(StandardCharsets.UTF_8));
    }

    private static String stringValue(Object value) {
        return value == null ? null : value.toString();
    }

    private static Integer intValue(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return Integer.valueOf(value.toString());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static Instant instantValue(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return Instant.parse(value.toString());
        } catch (RuntimeException ex) {
            return null;
        }
    }

    public String getEventIdentifier() {
        return eventIdentifier;
    }

    public String getAggregateIdentifier() {
        return aggregateIdentifier;
    }

    public Long getSequenceNumber() {
        return sequenceNumber;
    }

    public String getEventType() {
        return eventType;
    }

    public Instant getEventTimestamp() {
        return eventTimestamp;
    }

    public Integer getMetaVersion() {
        return metaVersion;
    }

    public String getService() {
        return service;
    }

    public String getAppVersion() {
        return appVersion;
    }

    public String getChannel() {
        return channel;
    }

    public String getActorType() {
        return actorType;
    }

    public String getActorId() {
        return actorId;
    }

    public String getUserId() {
        return userId;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getAccountId() {
        return accountId;
    }

    public String getSource() {
        return source;
    }

    public String getInitiatorId() {
        return initiatorId;
    }

    public String getRequestId() {
        return requestId;
    }

    public Instant getRequestTime() {
        return requestTime;
    }

    public String getTraceId() {
        return traceId;
    }

    public String getIp() {
        return ip;
    }

    public String getUserAgent() {
        return userAgent;
    }

    public String getClientId() {
        return clientId;
    }

    public String getSessionId() {
        return sessionId;
    }

    public String getDeviceId() {
        return deviceId;
    }

    public String getScopeType() {
        return scopeType;
    }

    public String getScopeId() {
        return scopeId;
    }

    public String getPolicyId() {
        return policyId;
    }

    public String getPolicyDecisionId() {
        return policyDecisionId;
    }
}
