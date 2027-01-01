package com.madbyf.synapse.shared.saga;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.madbyf.synapse.shared.audit.ActorType;
import com.madbyf.synapse.shared.audit.AuditChannel;
import com.madbyf.synapse.shared.audit.AuditKeys;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.common.AxonTransientException;
import org.axonframework.messaging.MetaData;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class SagaCommandSenderTest {

    private static final class TestTransientException extends AxonTransientException {
        TestTransientException(String message) {
            super(message);
        }
    }

    @Test
    void stampsSagaActorAndDeterministicRequestId() {
        CommandGateway gateway = mock(CommandGateway.class);
        Object command = new Object();
        when(gateway.send(eq(command), any(MetaData.class))).thenReturn(CompletableFuture.completedFuture("ok"));

        var sender = new SagaCommandSender(gateway);
        assertThat(sender.send("RegistrationSaga", "process-1", "reserve", "user-1", "trace-1", command))
                .isCompletedWithValue("ok");

        ArgumentCaptor<MetaData> metadata = ArgumentCaptor.forClass(MetaData.class);
        verify(gateway).send(eq(command), metadata.capture());
        assertThat(metadata.getValue())
                .containsEntry(AuditKeys.ACTOR_TYPE, ActorType.SAGA.name())
                .containsEntry(AuditKeys.CHANNEL, AuditChannel.SAGA.name())
                .containsEntry(AuditKeys.ACTOR_ID, "RegistrationSaga")
                .containsEntry(AuditKeys.SOURCE, "RegistrationSaga")
                .containsEntry(AuditKeys.INITIATOR_ID, "user-1")
                .containsEntry(AuditKeys.REQUEST_ID, "process-1:reserve")
                .containsEntry(AuditKeys.TRACE_ID, "trace-1");
    }

    @Test
    void compensationUsesDeterministicCompensateRequestId() {
        CommandGateway gateway = mock(CommandGateway.class);
        Object command = new Object();
        when(gateway.send(eq(command), any(MetaData.class))).thenReturn(CompletableFuture.completedFuture("ok"));

        new SagaCommandSender(gateway).sendCompensation(
                "RegistrationSaga", "process-1", "reserve", "user-1", "trace-1", command);

        ArgumentCaptor<MetaData> metadata = ArgumentCaptor.forClass(MetaData.class);
        verify(gateway).send(eq(command), metadata.capture());
        assertThat(metadata.getValue()).containsEntry(AuditKeys.REQUEST_ID, "process-1:reserve:compensate");
    }

    @Test
    void retriesTransientFailuresBounded() {
        CommandGateway gateway = mock(CommandGateway.class);
        Object command = new Object();
        AtomicInteger attempts = new AtomicInteger();
        when(gateway.send(eq(command), any(MetaData.class))).thenAnswer(invocation -> {
            int attempt = attempts.incrementAndGet();
            if (attempt < 3) {
                return CompletableFuture.failedFuture(new TestTransientException("transient"));
            }
            return CompletableFuture.completedFuture("ok");
        });

        var sender = new SagaCommandSender(gateway, 3);
        assertThat(sender.send("Saga", "p", "step", "user", "trace", command))
                .isCompletedWithValue("ok");
        verify(gateway, times(3)).send(eq(command), any(MetaData.class));
    }

    @Test
    void neverRetriesDomainRejection() {
        CommandGateway gateway = mock(CommandGateway.class);
        Object command = new Object();
        when(gateway.send(eq(command), any(MetaData.class)))
                .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("rejected")));

        var sender = new SagaCommandSender(gateway, 3);
        assertThatThrownBy(() -> sender.send("Saga", "p", "step", "user", "trace", command).join())
                .isInstanceOf(java.util.concurrent.CompletionException.class)
                .hasRootCauseInstanceOf(IllegalStateException.class)
                .hasRootCauseMessage("rejected");
        verify(gateway, times(1)).send(eq(command), any(MetaData.class));
    }
}
