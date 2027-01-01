package com.madbyf.synapse.axon.metadata;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import com.madbyf.synapse.shared.audit.ActorType;
import com.madbyf.synapse.shared.audit.AuditChannel;
import com.madbyf.synapse.shared.audit.AuditContext;
import com.madbyf.synapse.shared.audit.AuditContextMissingException;
import com.madbyf.synapse.shared.audit.AuditKeys;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.axonframework.commandhandling.CommandMessage;
import org.axonframework.commandhandling.GenericCommandMessage;
import org.axonframework.messaging.InterceptorChain;
import org.axonframework.messaging.Message;
import org.axonframework.messaging.MetaData;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.messaging.unitofwork.DefaultUnitOfWork;
import org.axonframework.messaging.unitofwork.UnitOfWork;
import org.axonframework.queryhandling.GenericQueryMessage;
import org.axonframework.queryhandling.QueryMessage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class CommandAuditInterceptorsTest {

    private final AuditMetadataProperties properties = properties();

    @AfterEach
    void clearContext() {
        AuditContextHolder.clear();
    }

    private static AuditMetadataProperties properties() {
        AuditMetadataProperties properties = new AuditMetadataProperties();
        properties.setService("asset");
        properties.setAppVersion("1.0.0");
        return properties;
    }

    private static AuditContext context() {
        return new AuditContext(
                AuditKeys.META_VERSION,
                "asset",
                "1.0.0",
                AuditChannel.API,
                ActorType.USER,
                "profile-1",
                "profile-1",
                "tenant-1",
                "account-1",
                null,
                "profile-1",
                "request-1",
                Instant.parse("2027-01-01T10:00:00Z"),
                "trace-1",
                "203.0.113.5",
                "agent",
                "client-1",
                null,
                null,
                null,
                null,
                null,
                null);
    }

    @Test
    void dispatchStampsAllContextKeysAndOverwritesClientAuditKeys() {
        AuditContextHolder.set(context());
        CommandMessage<?> message = GenericCommandMessage.asCommandMessage("command")
                .andMetaData(Map.of(AuditKeys.ACTOR_ID, "attacker", "businessKey", "value"));

        CommandMessage<?> intercepted = new CommandAuditDispatchInterceptor(properties)
                .handle(List.of(message))
                .apply(0, message);

        assertThat(intercepted.getMetaData())
                .containsEntry(AuditKeys.META_VERSION_KEY, 1)
                .containsEntry(AuditKeys.SERVICE, "asset")
                .containsEntry(AuditKeys.APP_VERSION, "1.0.0")
                .containsEntry(AuditKeys.CHANNEL, "API")
                .containsEntry(AuditKeys.ACTOR_TYPE, "USER")
                .containsEntry(AuditKeys.ACTOR_ID, "profile-1")
                .containsEntry(AuditKeys.USER_ID, "profile-1")
                .containsEntry(AuditKeys.ACCOUNT_ID, "account-1")
                .containsEntry(AuditKeys.TENANT_ID, "tenant-1")
                .containsEntry(AuditKeys.INITIATOR_ID, "profile-1")
                .containsEntry(AuditKeys.REQUEST_ID, "request-1")
                .containsEntry(AuditKeys.TRACE_ID, "trace-1")
                .containsEntry(AuditKeys.IP, "203.0.113.5")
                .containsEntry("businessKey", "value");
        AuditMetadataSanitizer.requireRequiredKeys(intercepted.getMetaData());
    }

    @Test
    void dispatchFailsClosedWithoutAuditContext() {
        CommandMessage<?> message = GenericCommandMessage.asCommandMessage("command");

        assertThatThrownBy(() -> new CommandAuditDispatchInterceptor(properties)
                        .handle(List.of(message))
                        .apply(0, message))
                .isInstanceOf(AuditContextMissingException.class)
                .extracting("code")
                .isEqualTo(AuditKeys.AUDIT_CONTEXT_MISSING_CODE);
    }

    @Test
    void explicitSystemActorIsAllowedWithoutRequestContext() {
        CommandMessage<?> message = GenericCommandMessage.asCommandMessage("command")
                .andMetaData(Map.of(
                        AuditKeys.ACTOR_TYPE, ActorType.SAGA.name(),
                        AuditKeys.CHANNEL, AuditChannel.SAGA.name(),
                        AuditKeys.ACTOR_ID, "RegistrationSaga",
                        AuditKeys.SOURCE, "RegistrationSaga",
                        AuditKeys.INITIATOR_ID, "profile-1",
                        AuditKeys.REQUEST_ID, "process-1:reserve",
                        AuditKeys.TRACE_ID, "trace-1"));

        CommandMessage<?> intercepted = new CommandAuditDispatchInterceptor(properties)
                .handle(List.of(message))
                .apply(0, message);

        assertThat(intercepted.getMetaData())
                .containsEntry(AuditKeys.META_VERSION_KEY, 1)
                .containsEntry(AuditKeys.SERVICE, "asset")
                .containsEntry(AuditKeys.APP_VERSION, "1.0.0")
                .containsEntry(AuditKeys.ACTOR_TYPE, "SAGA")
                .containsEntry(AuditKeys.SOURCE, "RegistrationSaga")
                .containsEntry(AuditKeys.INITIATOR_ID, "profile-1");
    }

    @Test
    void queryInterceptorStampsContextKeysForCorrelation() {
        AuditContextHolder.set(context());
        QueryMessage<String, String> message = new GenericQueryMessage<>("query", ResponseTypes.instanceOf(String.class));

        QueryMessage<?, ?> intercepted = new QueryAuditDispatchInterceptor(properties)
                .handle(List.of(message))
                .apply(0, message);

        assertThat(intercepted.getMetaData())
                .containsEntry(AuditKeys.ACTOR_ID, "profile-1")
                .containsEntry(AuditKeys.TRACE_ID, "trace-1")
                .containsEntry(AuditKeys.IP, "203.0.113.5");
    }

    @Test
    void correlationProviderCopiesKnownKeysExceptCorrelationId() {
        AuditContextHolder.set(context());
        Message<?> message = GenericCommandMessage.asCommandMessage("command")
                .withMetaData(Map.of(
                        AuditKeys.ACTOR_ID, "profile-1",
                        AuditKeys.IP, "203.0.113.5",
                        AuditKeys.CORRELATION_ID, "should-not-copy",
                        "unknown", "ignored"));

        Map<String, ?> correlation = new AuditCorrelationDataProvider().correlationDataFor(message);

        assertThat((Map<String, Object>) correlation)
                .containsEntry(AuditKeys.ACTOR_ID, "profile-1")
                .containsEntry(AuditKeys.IP, "203.0.113.5")
                .containsEntry(AuditKeys.TRACE_ID, "trace-1")
                .doesNotContainKeys(AuditKeys.CORRELATION_ID, "unknown");
    }

    @Test
    void handlerInterceptorRechecksRequiredKeysAndRethrows() throws Exception {
        CommandMessage<?> message = GenericCommandMessage.asCommandMessage("command");

        assertThatThrownBy(() -> new CommandAuditHandlerInterceptor()
                        .handle(new DefaultUnitOfWork<>(message), mock(InterceptorChain.class)))
                .isInstanceOf(AuditContextMissingException.class);
    }

    @Test
    void handlerInterceptorRethrowsHandlerFailure() throws Exception {
        CommandMessage<?> message = GenericCommandMessage.asCommandMessage("command");
        AuditContextHolder.set(context());
        CommandMessage<?> intercepted = new CommandAuditDispatchInterceptor(properties)
                .handle(List.of(message))
                .apply(0, message);
        UnitOfWork<CommandMessage<?>> uow = new DefaultUnitOfWork<>(intercepted);
        InterceptorChain chain = () -> {
            throw new IllegalStateException("boom");
        };

        assertThatThrownBy(() -> new CommandAuditHandlerInterceptor().handle(uow, chain))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("boom");
    }

    @Test
    void aggregateErrorLoggingInterceptorRethrowsCriticalFailure() throws Exception {
        CommandMessage<?> message = GenericCommandMessage.asCommandMessage("command");
        AuditContextHolder.set(context());
        CommandMessage<?> intercepted = new CommandAuditDispatchInterceptor(properties)
                .handle(List.of(message))
                .apply(0, message);
        UnitOfWork<CommandMessage<?>> uow = new DefaultUnitOfWork<>(intercepted);
        InterceptorChain chain = () -> {
            throw new IllegalArgumentException("critical");
        };

        assertThatThrownBy(() -> new AggregateErrorLoggingInterceptor().handle(uow, chain))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("critical");
    }
}
