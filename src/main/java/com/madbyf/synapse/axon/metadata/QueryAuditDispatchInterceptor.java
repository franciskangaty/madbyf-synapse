package com.madbyf.synapse.axon.metadata;

import java.util.List;
import java.util.function.BiFunction;
import org.axonframework.messaging.Message;
import org.axonframework.messaging.MessageDispatchInterceptor;
import org.axonframework.queryhandling.QueryMessage;

/** Stamps audit metadata on queries for correlation. */
public class QueryAuditDispatchInterceptor implements MessageDispatchInterceptor<QueryMessage<?, ?>> {

    private final AuditMetadataProperties properties;

    public QueryAuditDispatchInterceptor(AuditMetadataProperties properties) {
        this.properties = properties;
    }

    @Override
    public BiFunction<Integer, QueryMessage<?, ?>, QueryMessage<?, ?>> handle(
            List<? extends QueryMessage<?, ?>> messages) {
        return (index, message) -> withMetaData(
                message, AuditMetadataSupport.queryMetadata(message, properties));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static QueryMessage<?, ?> withMetaData(QueryMessage<?, ?> message, java.util.Map<String, Object> metadata) {
        return (QueryMessage<?, ?>) ((Message) message).withMetaData(metadata);
    }
}
