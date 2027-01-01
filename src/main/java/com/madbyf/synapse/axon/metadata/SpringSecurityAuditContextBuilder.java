package com.madbyf.synapse.axon.metadata;

import com.madbyf.synapse.shared.audit.ActorType;
import com.madbyf.synapse.shared.audit.AuditChannel;
import com.madbyf.synapse.shared.audit.AuditContext;
import com.madbyf.synapse.shared.audit.AuditKeys;
import jakarta.servlet.http.HttpServletRequest;
import java.lang.reflect.Method;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;

/** Builds audit metadata from the authenticated Spring Security principal and the HTTP request. */
public class SpringSecurityAuditContextBuilder implements AuditContextBuilder {

    private final AuditMetadataProperties properties;

    public SpringSecurityAuditContextBuilder(AuditMetadataProperties properties) {
        this.properties = properties;
    }

    @Override
    public AuditContext build(HttpServletRequest request, Authentication authentication) {
        boolean authenticated = authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken);
        String userId = authenticated ? resolveUserId(authentication) : null;
        String accountId = authenticated ? resolveAccountId(authentication) : null;
        String tenantId = authenticated ? resolveTenantId(authentication) : null;
        String clientId = authenticated ? resolveClaim(authentication, "client_id", "azp") : null;

        ActorType actorType;
        String actorId;
        if (!authenticated) {
            actorType = ActorType.ANONYMOUS;
            actorId = "anonymous";
        } else {
            actorType = ActorType.USER;
            actorId = userId;
            if (actorId == null || actorId.isBlank()) {
                actorId = authentication.getName();
            }
            if (userId == null || userId.isBlank()) {
                userId = actorId;
            }
        }

        String requestId = AuditMetadataSanitizer.sanitize(request.getHeader("Idempotency-Key"), 128);
        String userAgent = AuditMetadataSanitizer.sanitize(
                request.getHeader("User-Agent"), AuditMetadataSanitizer.MAX_USER_AGENT_LENGTH);
        String sessionId = null;
        var session = request.getSession(false);
        if (session != null) {
            sessionId = AuditMetadataSanitizer.sanitize(session.getId(), 128);
        }
        String traceId = AuditMetadataSanitizer.sanitize(
                (String) request.getAttribute("madbyf.audit.traceId"), 128);
        if (traceId == null) {
            traceId = UUID.randomUUID().toString();
            request.setAttribute("madbyf.audit.traceId", traceId);
        }

        String service = AuditMetadataSanitizer.sanitize(properties.getService(), 128);
        String appVersion = AuditMetadataSanitizer.sanitize(properties.getAppVersion(), 128);
        String ip = resolveIp(request);
        AuditChannel channel = resolveChannel(request);

        return new AuditContext(
                AuditKeys.META_VERSION,
                service,
                appVersion,
                channel,
                actorType,
                AuditMetadataSanitizer.sanitize(actorId, 256),
                AuditMetadataSanitizer.sanitize(userId, 256),
                AuditMetadataSanitizer.sanitize(tenantId, 256),
                AuditMetadataSanitizer.sanitize(accountId, 256),
                null,
                AuditMetadataSanitizer.sanitize(actorId, 256),
                requestId,
                Instant.now(),
                traceId,
                AuditMetadataSanitizer.sanitize(ip, 64),
                userAgent,
                AuditMetadataSanitizer.sanitize(clientId, 256),
                sessionId,
                null,
                auditAttribute(request, "scopeType"),
                auditAttribute(request, "scopeId"),
                auditAttribute(request, "policyId"),
                auditAttribute(request, "policyDecisionId"));
    }

    private AuditChannel resolveChannel(HttpServletRequest request) {
        String path = request.getRequestURI();
        if (path != null && (path.startsWith("/login")
                || path.startsWith("/logout")
                || path.startsWith("/oauth2")
                || path.startsWith("/user")
                || path.startsWith("/.well-known"))) {
            return AuditChannel.SECURITY;
        }
        String channel = AuditMetadataSanitizer.sanitize((String) request.getAttribute("madbyf.audit.channel"), 32);
        if (channel != null) {
            try {
                return AuditChannel.valueOf(channel.toUpperCase(java.util.Locale.ROOT));
            } catch (IllegalArgumentException ignored) {
                // fall through to API
            }
        }
        return AuditChannel.API;
    }

    private String resolveIp(HttpServletRequest request) {
        String remote = request.getRemoteAddr();
        if (properties.isTrustForwardedHeaders()
                && remote != null
                && properties.getTrustedProxies().contains(remote)) {
            String forwarded = request.getHeader("X-Forwarded-For");
            if (forwarded != null && !forwarded.isBlank()) {
                return forwarded.split(",")[0].trim();
            }
        }
        return remote;
    }

    private static String auditAttribute(HttpServletRequest request, String name) {
        Object value = request.getAttribute("madbyf.audit." + name);
        return value == null ? null : AuditMetadataSanitizer.sanitize(value.toString(), 256);
    }

    private static String resolveUserId(Authentication authentication) {
        Object principal = authentication.getPrincipal();
        String value = invokeString(principal, "userId");
        if (value == null || value.isBlank()) {
            value = resolveClaim(authentication, "userId", "user_id", "sub");
        }
        if (value == null || value.isBlank()) {
            value = authentication.getName();
        }
        return value;
    }

    private static String resolveAccountId(Authentication authentication) {
        Object principal = authentication.getPrincipal();
        String value = invokeString(principal, "accountId");
        if (value == null || value.isBlank()) {
            value = resolveClaim(authentication, "accountId", "account_id");
        }
        return value;
    }

    private static String resolveTenantId(Authentication authentication) {
        Object principal = authentication.getPrincipal();
        String value = invokeString(principal, "tenantId");
        if (value == null || value.isBlank()) {
            value = resolveClaim(authentication, "tenantId", "tenant_id");
        }
        return value;
    }

    private static String resolveClaim(Authentication authentication, String... claimNames) {
        Object token = invokeStringObject(authentication, "getToken");
        if (token == null) {
            token = authentication;
        }
        Object claims = invokeStringObject(token, "getClaims");
        if (claims instanceof Map<?, ?> map) {
            for (String name : claimNames) {
                Object value = map.get(name);
                if (value != null && !value.toString().isBlank()) {
                    return value.toString();
                }
            }
        }
        for (String name : claimNames) {
            Object claim = invokeWithArgument(token, "getClaim", String.class, name);
            if (claim != null && !claim.toString().isBlank()) {
                return claim.toString();
            }
        }
        return null;
    }

    private static String invokeString(Object target, String methodName) {
        Object value = invokeStringObject(target, methodName);
        return value == null ? null : value.toString();
    }

    private static Object invokeStringObject(Object target, String methodName) {
        if (target == null) {
            return null;
        }
        try {
            Method method = target.getClass().getMethod(methodName);
            if (!method.canAccess(target)) {
                method.trySetAccessible();
            }
            return method.invoke(target);
        } catch (ReflectiveOperationException ignored) {
            return null;
        }
    }

    private static Object invokeWithArgument(
            Object target, String methodName, Class<?> parameterType, Object argument) {
        if (target == null) {
            return null;
        }
        try {
            Method method = target.getClass().getMethod(methodName, parameterType);
            if (!method.canAccess(target)) {
                method.trySetAccessible();
            }
            return method.invoke(target, argument);
        } catch (ReflectiveOperationException ignored) {
            return null;
        }
    }
}
