package com.madbyf.synapse.config.security;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import org.springframework.security.core.AuthenticatedPrincipal;
import org.springframework.security.core.GrantedAuthority;

/**
 * Authenticated Madbyf principal.
 *
 * <p>{@code userId} is the active profile identity; {@code accountId} and
 * {@code tenantId} are optional context carried by the token when available.
 */
public record MadbyfPrincipal(
        String userId,
        String accountId,
        String tenantId,
        Collection<GrantedAuthority> authorities) implements AuthenticatedPrincipal {

    public MadbyfPrincipal {
        Objects.requireNonNull(userId, "userId");
        authorities = List.copyOf(Objects.requireNonNull(authorities, "authorities"));
    }

    @Override
    public String getName() {
        return userId;
    }
}
