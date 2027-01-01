package com.madbyf.synapse.axon.metadata;

import com.madbyf.synapse.shared.audit.AuditContext;
import com.madbyf.synapse.shared.audit.AuditKeys;
import java.util.LinkedHashMap;
import java.util.Map;
import org.axonframework.messaging.Message;
import org.axonframework.messaging.correlation.CorrelationDataProvider;

/** Copies audit keys from a command/event onto every event produced in its unit of work. */
public class AuditCorrelationDataProvider implements CorrelationDataProvider {

    @Override
    public Map<String, ?> correlationDataFor(Message<?> message) {
        Map<String, Object> data = new LinkedHashMap<>();
        AuditMetadataSanitizer.copyKnown(message.getMetaData()).forEach((key, value) -> {
            if (!AuditKeys.CORRELATION_ID.equals(key)) {
                data.put(key, value);
            }
        });
        AuditContext context = AuditContextHolder.get();
        if (context != null) {
            context.toMetadata().forEach(data::putIfAbsent);
        }
        return data;
    }
}
