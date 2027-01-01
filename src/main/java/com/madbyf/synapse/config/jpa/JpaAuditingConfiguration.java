package com.madbyf.synapse.config.jpa;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/** JPA auditing uses the Axon unit-of-work auditor and event-timestamp provider. */
@Configuration
@EnableJpaAuditing(auditorAwareRef = "axonAuditAuditorAware", dateTimeProviderRef = "axonAuditDateTimeProvider")
public class JpaAuditingConfiguration {}
