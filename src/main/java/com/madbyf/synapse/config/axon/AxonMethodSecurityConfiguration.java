package com.madbyf.synapse.config.axon;

import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

/**
 * Enables method security for temporary endpoint scope guards.
 *
 * <p>TODO: temporary scope checks may change; {@code @Policy} may be the only remaining guard in the future.
 */
@Configuration
@EnableMethodSecurity
public class AxonMethodSecurityConfiguration {}
