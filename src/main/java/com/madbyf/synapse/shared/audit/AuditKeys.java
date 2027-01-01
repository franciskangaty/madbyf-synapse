package com.madbyf.synapse.shared.audit;

import java.util.Set;

/** Fixed, versioned set of technical audit metadata keys. Adding a key changes {@link #META_VERSION}. */
public final class AuditKeys {

    public static final int META_VERSION = 1;

    public static final String META_VERSION_KEY = "metaVersion";
    public static final String SERVICE = "service";
    public static final String APP_VERSION = "appVersion";
    public static final String CHANNEL = "channel";
    public static final String ACTOR_TYPE = "actorType";
    public static final String ACTOR_ID = "actorId";
    public static final String USER_ID = "userId";
    public static final String TENANT_ID = "tenantId";
    public static final String ACCOUNT_ID = "accountId";
    public static final String SOURCE = "source";
    public static final String INITIATOR_ID = "initiatorId";
    public static final String REQUEST_ID = "requestId";
    public static final String REQUEST_TIME = "requestTime";
    public static final String TRACE_ID = "traceId";
    public static final String CORRELATION_ID = "correlationId";
    public static final String IP = "ip";
    public static final String USER_AGENT = "userAgent";
    public static final String CLIENT_ID = "clientId";
    public static final String SESSION_ID = "sessionId";
    public static final String DEVICE_ID = "deviceId";
    public static final String SCOPE_TYPE = "scopeType";
    public static final String SCOPE_ID = "scopeId";
    public static final String POLICY_ID = "policyId";
    public static final String POLICY_DECISION_ID = "policyDecisionId";

    public static final String AUDIT_CONTEXT_MISSING_CODE = "AUDIT_CONTEXT_MISSING";

    public static final Set<String> REQUIRED_KEYS = Set.of(
            META_VERSION_KEY,
            SERVICE,
            APP_VERSION,
            CHANNEL,
            ACTOR_TYPE,
            ACTOR_ID,
            INITIATOR_ID,
            TRACE_ID);

    public static final Set<String> KNOWN_KEYS = Set.of(
            META_VERSION_KEY,
            SERVICE,
            APP_VERSION,
            CHANNEL,
            ACTOR_TYPE,
            ACTOR_ID,
            USER_ID,
            TENANT_ID,
            ACCOUNT_ID,
            SOURCE,
            INITIATOR_ID,
            REQUEST_ID,
            REQUEST_TIME,
            TRACE_ID,
            CORRELATION_ID,
            IP,
            USER_AGENT,
            CLIENT_ID,
            SESSION_ID,
            DEVICE_ID,
            SCOPE_TYPE,
            SCOPE_ID,
            POLICY_ID,
            POLICY_DECISION_ID);

    private AuditKeys() {}
}
