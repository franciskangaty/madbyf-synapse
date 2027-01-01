package com.madbyf.synapse.config.axon;

import com.madbyf.synapse.axon.metadata.AggregateErrorLoggingInterceptor;
import com.madbyf.synapse.axon.metadata.AuditContextBuilder;
import com.madbyf.synapse.axon.metadata.AuditContextFilter;
import com.madbyf.synapse.axon.metadata.AuditCorrelationDataProvider;
import com.madbyf.synapse.axon.metadata.AuditMetadataProperties;
import com.madbyf.synapse.axon.metadata.CommandAuditDispatchInterceptor;
import com.madbyf.synapse.axon.metadata.CommandAuditHandlerInterceptor;
import com.madbyf.synapse.axon.metadata.QueryAuditDispatchInterceptor;
import com.madbyf.synapse.axon.metadata.SpringSecurityAuditContextBuilder;
import com.madbyf.synapse.shared.saga.SagaCommandSender;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

/** Wires Axon audit metadata, correlation, logging and saga command dispatch. */
@Configuration
public class AxonAuditConfiguration {

    @Bean
    @ConfigurationProperties(prefix = "madbyf.audit")
    AuditMetadataProperties auditMetadataProperties(Environment environment) {
        AuditMetadataProperties properties = new AuditMetadataProperties();
        properties.setService(environment.getProperty("spring.application.name", "synapse"));
        properties.setAppVersion(environment.getProperty("madbyf.audit.app-version", "unknown"));
        return properties;
    }

    @Bean
    AuditContextBuilder auditContextBuilder(AuditMetadataProperties properties) {
        return new SpringSecurityAuditContextBuilder(properties);
    }

    @Bean
    AuditContextFilter auditContextFilter(AuditContextBuilder auditContextBuilder) {
        return new AuditContextFilter(auditContextBuilder);
    }

    @Bean
    CommandAuditDispatchInterceptor commandAuditDispatchInterceptor(AuditMetadataProperties properties) {
        return new CommandAuditDispatchInterceptor(properties);
    }

    @Bean
    QueryAuditDispatchInterceptor queryAuditDispatchInterceptor(AuditMetadataProperties properties) {
        return new QueryAuditDispatchInterceptor(properties);
    }

    @Bean
    CommandAuditHandlerInterceptor commandAuditHandlerInterceptor() {
        return new CommandAuditHandlerInterceptor();
    }

    @Bean
    AggregateErrorLoggingInterceptor aggregateErrorLoggingInterceptor() {
        return new AggregateErrorLoggingInterceptor();
    }

    @Bean
    AuditCorrelationDataProvider auditCorrelationDataProvider() {
        return new AuditCorrelationDataProvider();
    }

    @Bean
    SagaCommandSender sagaCommandSender(CommandGateway commandGateway) {
        return new SagaCommandSender(commandGateway);
    }
}
