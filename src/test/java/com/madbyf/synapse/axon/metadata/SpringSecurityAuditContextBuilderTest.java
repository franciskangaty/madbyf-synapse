package com.madbyf.synapse.axon.metadata;

import static org.assertj.core.api.Assertions.assertThat;

import com.madbyf.synapse.shared.audit.ActorType;
import com.madbyf.synapse.shared.audit.AuditChannel;
import com.madbyf.synapse.shared.audit.AuditContext;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

class SpringSecurityAuditContextBuilderTest {

    record TestPrincipal(String userId, String accountId, String tenantId) {}

    private final AuditMetadataProperties properties = new AuditMetadataProperties();

    SpringSecurityAuditContextBuilderTest() {
        properties.setService("asset");
        properties.setAppVersion("1.2.3");
    }

    @Test
    void buildsMetadataFromAuthenticatedPrincipalAndRequest() {
        properties.setTrustForwardedHeaders(true);
        properties.setTrustedProxies(List.of("10.0.0.1"));
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/1.0/assets");
        request.setRemoteAddr("10.0.0.1");
        request.addHeader("X-Forwarded-For", "203.0.113.9, 10.0.0.1");
        request.addHeader("Idempotency-Key", "request-123");
        request.addHeader("User-Agent", "test-agent");
        request.addHeader("X-User-Id", "attacker");
        request.addHeader("X-Actor-Id", "attacker");
        var auth = new UsernamePasswordAuthenticationToken(
                new TestPrincipal("profile-1", "account-1", "tenant-1"),
                "n/a",
                List.of(new SimpleGrantedAuthority("SCOPE_read")));

        Instant before = Instant.now();
        AuditContext context = new SpringSecurityAuditContextBuilder(properties).build(request, auth);
        Instant after = Instant.now();

        assertThat(context.service()).isEqualTo("asset");
        assertThat(context.appVersion()).isEqualTo("1.2.3");
        assertThat(context.channel()).isEqualTo(AuditChannel.API);
        assertThat(context.actorType()).isEqualTo(ActorType.USER);
        assertThat(context.actorId()).isEqualTo("profile-1");
        assertThat(context.userId()).isEqualTo("profile-1");
        assertThat(context.accountId()).isEqualTo("account-1");
        assertThat(context.tenantId()).isEqualTo("tenant-1");
        assertThat(context.initiatorId()).isEqualTo("profile-1");
        assertThat(context.requestId()).isEqualTo("request-123");
        assertThat(context.traceId()).isNotBlank();
        assertThat(context.ip()).isEqualTo("203.0.113.9");
        assertThat(context.userAgent()).isEqualTo("test-agent");
        assertThat(context.requestTime()).isBetween(before, after);
        Map<String, Object> metadata = context.toMetadata();
        assertThat(metadata).containsEntry("metaVersion", 1);
        assertThat(metadata).containsEntry("actorId", "profile-1");
    }

    @Test
    void ignoresForwardedForFromUntrustedProxy() {
        properties.setTrustForwardedHeaders(true);
        properties.setTrustedProxies(List.of("10.0.0.2"));
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/1.0/assets");
        request.setRemoteAddr("10.0.0.1");
        request.addHeader("X-Forwarded-For", "198.51.100.4");

        AuditContext context = new SpringSecurityAuditContextBuilder(properties).build(request, null);

        assertThat(context.ip()).isEqualTo("10.0.0.1");
    }

    @Test
    void buildsAnonymousContextWithoutAuthentication() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/1.0/public");
        request.setRemoteAddr("192.0.2.10");

        AuditContext context = new SpringSecurityAuditContextBuilder(properties).build(request, null);

        assertThat(context.actorType()).isEqualTo(ActorType.ANONYMOUS);
        assertThat(context.actorId()).isEqualTo("anonymous");
        assertThat(context.initiatorId()).isEqualTo("anonymous");
        assertThat(context.ip()).isEqualTo("192.0.2.10");
    }

    @Test
    void anonymousAuthenticationTokenIsAnonymous() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/1.0/public");
        var auth = new AnonymousAuthenticationToken(
                "key", "anonymousUser", List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS")));

        AuditContext context = new SpringSecurityAuditContextBuilder(properties).build(request, auth);

        assertThat(context.actorType()).isEqualTo(ActorType.ANONYMOUS);
        assertThat(context.actorId()).isEqualTo("anonymous");
    }
}
