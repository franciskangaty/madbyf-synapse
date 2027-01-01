package com.madbyf.synapse.config.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Optional claim names used by the Madbyf principal.
 *
 * <p>The standard token subject and authority claims are configured through
 * Spring Boot's {@code spring.security.oauth2.resourceserver.jwt.*} properties.
 */
@ConfigurationProperties("madbyf.security.resource.claims")
public record ClaimsProperties(
        @DefaultValue("accountId") String accountIdClaim,
        @DefaultValue("tenantId") String tenantIdClaim) {

    public ClaimsProperties {
        accountIdClaim = accountIdClaim == null || accountIdClaim.isBlank() ? "accountId" : accountIdClaim;
        tenantIdClaim = tenantIdClaim == null || tenantIdClaim.isBlank() ? "tenantId" : tenantIdClaim;
    }
}
