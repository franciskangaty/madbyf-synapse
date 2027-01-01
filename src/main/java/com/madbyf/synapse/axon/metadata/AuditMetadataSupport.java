package com.madbyf.synapse.axon.metadata;

import com.madbyf.synapse.shared.audit.ActorType;
import com.madbyf.synapse.shared.audit.AuditContext;
import com.madbyf.synapse.shared.audit.AuditContextMissingException;
import com.madbyf.synapse.shared.audit.AuditKeys;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.axonframework.messaging.Message;

/** Shared metadata merging rules for command and query dispatch interceptors. */
final class AuditMetadataSupport {

    private static final Set<String> SYSTEM_ACTORS = Set.of(
            ActorType.SAGA.name(), ActorType.SCHEDULER.name(), ActorType.SYSTEM.name());

    private AuditMetadataSupport() {}

    static Map<String, Object> commandMetadata(
            Message<?> message, AuditMetadataProperties properties) {
        Map<String, Object> existing = new LinkedHashMap<>(message.getMetaData());
        Map<String, Object> existingAudit = AuditMetadataSanitizer.copyKnown(existing);
        if (isExplicitSystemActor(existingAudit)) {
            Map<String, Object> result = new LinkedHashMap<>(existing);
            result.putAll(existingAudit);
            fillCommonDefaults(result, properties);
            AuditMetadataSanitizer.requireRequiredKeys(result);
            return result;
        }

        AuditContext context = AuditContextHolder.get();
        if (context == null) {
            throw new AuditContextMissingException(
                    AuditKeys.AUDIT_CONTEXT_MISSING_CODE
                            + ": command dispatched without an audit context or explicit system actor");
        }
        Map<String, Object> result = new LinkedHashMap<>(existing);
        result.keySet().removeAll(AuditKeys.KNOWN_KEYS);
        result.putAll(context.toMetadata());
        fillCommonDefaults(result, properties);
        AuditMetadataSanitizer.requireRequiredKeys(result);
        return result;
    }

    static Map<String, Object> queryMetadata(
            Message<?> message, AuditMetadataProperties properties) {
        Map<String, Object> existing = new LinkedHashMap<>(message.getMetaData());
        Map<String, Object> existingAudit = AuditMetadataSanitizer.copyKnown(existing);
        AuditContext context = AuditContextHolder.get();
        if (context == null && !isExplicitSystemActor(existingAudit)) {
            return existing;
        }
        Map<String, Object> result = new LinkedHashMap<>(existing);
        result.keySet().removeAll(AuditKeys.KNOWN_KEYS);
        if (isExplicitSystemActor(existingAudit)) {
            result.putAll(existingAudit);
        } else {
            result.putAll(context.toMetadata());
        }
        fillCommonDefaults(result, properties);
        return result;
    }

    static boolean isExplicitSystemActor(Map<String, ?> metadata) {
        Object actorType = metadata.get(AuditKeys.ACTOR_TYPE);
        return actorType != null && SYSTEM_ACTORS.contains(String.valueOf(actorType));
    }

    static void fillCommonDefaults(Map<String, Object> metadata, AuditMetadataProperties properties) {
        metadata.putIfAbsent(AuditKeys.META_VERSION_KEY, AuditKeys.META_VERSION);
        String service = AuditMetadataSanitizer.sanitize(properties.getService(), 128);
        if (service != null) {
            metadata.putIfAbsent(AuditKeys.SERVICE, service);
        }
        String appVersion = AuditMetadataSanitizer.sanitize(properties.getAppVersion(), 128);
        if (appVersion != null) {
            metadata.putIfAbsent(AuditKeys.APP_VERSION, appVersion);
        }
        if (metadata.get(AuditKeys.ACTOR_ID) != null && metadata.get(AuditKeys.INITIATOR_ID) == null) {
            metadata.put(AuditKeys.INITIATOR_ID, metadata.get(AuditKeys.ACTOR_ID));
        }
    }
}
