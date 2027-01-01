package com.madbyf.synapse.config.security;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Objects;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.util.StringUtils;

/** Converts a verified JWT into a Madbyf principal and Spring Security authentication. */
public final class MadbyfJwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final String userIdClaim;
    private final String accountIdClaim;
    private final String tenantIdClaim;
    private final Converter<Jwt, Collection<GrantedAuthority>> authoritiesConverter;

    public MadbyfJwtAuthenticationConverter(
            String userIdClaim,
            String accountIdClaim,
            String tenantIdClaim,
            Converter<Jwt, Collection<GrantedAuthority>> authoritiesConverter) {
        this.userIdClaim = requireText(userIdClaim, "userIdClaim");
        this.accountIdClaim = requireText(accountIdClaim, "accountIdClaim");
        this.tenantIdClaim = requireText(tenantIdClaim, "tenantIdClaim");
        this.authoritiesConverter = Objects.requireNonNull(authoritiesConverter, "authoritiesConverter");
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        String userId = claimAsString(jwt, userIdClaim);
        if (!StringUtils.hasText(userId)) {
            throw new InvalidBearerTokenException("JWT is missing required claim: " + userIdClaim);
        }

        Collection<GrantedAuthority> authorities = new LinkedHashSet<>(authoritiesConverter.convert(jwt));
        MadbyfPrincipal principal = new MadbyfPrincipal(
                userId,
                claimAsString(jwt, accountIdClaim),
                claimAsString(jwt, tenantIdClaim),
                authorities);
        return new JwtAuthenticationToken(jwt, principal, principal.authorities());
    }

    private static String claimAsString(Jwt jwt, String claimName) {
        if (!jwt.hasClaim(claimName)) {
            return null;
        }
        Object value = jwt.getClaim(claimName);
        if (value == null) {
            return null;
        }
        String text = value.toString();
        return StringUtils.hasText(text) ? text : null;
    }

    private static String requireText(String value, String name) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return value;
    }
}
