package com.madbyf.synapse.axon.metadata;

import com.madbyf.synapse.shared.audit.AuditContextMissingException;
import com.madbyf.synapse.shared.audit.AuditKeys;
import java.util.LinkedHashMap;
import java.util.Map;

/** Sanitizes audit metadata values and validates required keys. */
public final class AuditMetadataSanitizer {

    public static final int MAX_VALUE_LENGTH = 512;
    public static final int MAX_USER_AGENT_LENGTH = 256;

    private AuditMetadataSanitizer() {}

    public static String sanitize(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        String cleaned = trimmed.replaceAll("[\\p{Cntrl}&&[^\\t]]", "");
        return cleaned.length() <= maxLength ? cleaned : cleaned.substring(0, maxLength);
    }

    public static Map<String, Object> copyKnown(Map<String, ?> source) {
        Map<String, Object> result = new LinkedHashMap<>();
        if (source == null) {
            return result;
        }
        for (Map.Entry<String, ?> entry : source.entrySet()) {
            if (!AuditKeys.KNOWN_KEYS.contains(entry.getKey()) || entry.getValue() == null) {
                continue;
            }
            String value = String.valueOf(entry.getValue());
            String sanitized = sanitize(value, MAX_VALUE_LENGTH);
            if (sanitized != null) {
                result.put(entry.getKey(), sanitized);
            }
        }
        return result;
    }

    public static void requireRequiredKeys(Map<String, ?> metadata) {
        for (String key : AuditKeys.REQUIRED_KEYS) {
            Object value = metadata == null ? null : metadata.get(key);
            if (value == null || String.valueOf(value).isBlank()) {
                throw new AuditContextMissingException(
                        AuditKeys.AUDIT_CONTEXT_MISSING_CODE + ": missing required audit metadata key '" + key + "'");
            }
        }
    }
}
