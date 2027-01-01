package com.madbyf.synapse.shared.saga;

import com.madbyf.synapse.shared.audit.ActorType;
import com.madbyf.synapse.shared.audit.AuditChannel;
import com.madbyf.synapse.shared.audit.AuditKeys;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.common.AxonTransientException;
import org.axonframework.messaging.MetaData;

/**
 * Sends commands from sagas with deterministic request ids and SAGA actor metadata.
 *
 * <p>Only transient failures are retried, up to a small bounded number of attempts. Domain rejections are never
 * retried automatically.
 */
public class SagaCommandSender {

    public static final int DEFAULT_MAX_ATTEMPTS = 3;

    private final CommandGateway commandGateway;
    private final int maxAttempts;

    public SagaCommandSender(CommandGateway commandGateway) {
        this(commandGateway, DEFAULT_MAX_ATTEMPTS);
    }

    public SagaCommandSender(CommandGateway commandGateway, int maxAttempts) {
        this.commandGateway = Objects.requireNonNull(commandGateway, "commandGateway");
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("maxAttempts must be at least 1");
        }
        this.maxAttempts = maxAttempts;
    }

    public CompletableFuture<Object> send(
            String sagaName, String processId, String step, String initiatorId, String traceId, Object command) {
        return sendWithRequestId(sagaName, processId + ":" + step, initiatorId, traceId, command, 1);
    }

    public CompletableFuture<Object> sendCompensation(
            String sagaName, String processId, String step, String initiatorId, String traceId, Object command) {
        return sendWithRequestId(sagaName, processId + ":" + step + ":compensate", initiatorId, traceId, command, 1);
    }

    private CompletableFuture<Object> sendWithRequestId(
            String sagaName,
            String requestId,
            String initiatorId,
            String traceId,
            Object command,
            int attempt) {
        requireText(sagaName, "sagaName");
        requireText(requestId, "requestId");
        requireText(initiatorId, "initiatorId");
        requireText(traceId, "traceId");
        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put(AuditKeys.ACTOR_TYPE, ActorType.SAGA.name());
        metadata.put(AuditKeys.CHANNEL, AuditChannel.SAGA.name());
        metadata.put(AuditKeys.ACTOR_ID, sagaName);
        metadata.put(AuditKeys.SOURCE, sagaName);
        metadata.put(AuditKeys.INITIATOR_ID, initiatorId);
        metadata.put(AuditKeys.REQUEST_ID, requestId);
        metadata.put(AuditKeys.TRACE_ID, traceId);

        return commandGateway
                .send(command, MetaData.from(metadata))
                .handle((result, error) -> {
                    if (error == null) {
                        return CompletableFuture.completedFuture(result);
                    }
                    Throwable cause = unwrap(error);
                    if (attempt >= maxAttempts || !isTransient(cause)) {
                        return CompletableFuture.failedFuture(cause);
                    }
                    return sendWithRequestId(sagaName, requestId, initiatorId, traceId, command, attempt + 1);
                })
                .thenCompose(future -> future);
    }

    private static boolean isTransient(Throwable error) {
        Throwable current = error;
        while (current != null) {
            if (current instanceof AxonTransientException) {
                return true;
            }
            current = current.getCause() == current ? null : current.getCause();
        }
        return false;
    }

    private static Throwable unwrap(Throwable error) {
        Throwable current = error;
        while ((current instanceof CompletionException || current instanceof java.util.concurrent.ExecutionException)
                && current.getCause() != null) {
            current = current.getCause();
        }
        return current;
    }

    private static void requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }
}
