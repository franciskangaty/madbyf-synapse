package com.madbyf.synapse.axon.metadata;

import java.util.List;
import java.util.function.BiFunction;
import org.axonframework.commandhandling.CommandMessage;
import org.axonframework.messaging.Message;
import org.axonframework.messaging.MessageDispatchInterceptor;

/** Stamps audit metadata on every command and fails closed without an audit context. */
public class CommandAuditDispatchInterceptor implements MessageDispatchInterceptor<CommandMessage<?>> {

    private final AuditMetadataProperties properties;

    public CommandAuditDispatchInterceptor(AuditMetadataProperties properties) {
        this.properties = properties;
    }

    @Override
    public BiFunction<Integer, CommandMessage<?>, CommandMessage<?>> handle(
            List<? extends CommandMessage<?>> messages) {
        return (index, message) -> withMetaData(
                message, AuditMetadataSupport.commandMetadata(message, properties));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static CommandMessage<?> withMetaData(CommandMessage<?> message, java.util.Map<String, Object> metadata) {
        return (CommandMessage<?>) ((Message) message).withMetaData(metadata);
    }
}
