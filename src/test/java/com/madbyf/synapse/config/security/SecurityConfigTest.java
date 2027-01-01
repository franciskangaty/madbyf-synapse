package com.madbyf.synapse.config.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.AuthenticatedPrincipal;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@WebMvcTest
@Import({SecurityConfig.class, SecurityConfigTest.TestController.class, SecurityConfigTest.TestBeans.class})
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "madbyf.security.cors.allowed-origins[0]=https://app.example.test",
        "madbyf.security.cors.allowed-methods=GET,POST,PUT,PATCH,DELETE,OPTIONS",
        "madbyf.security.cors.allowed-headers=Authorization,Content-Type,Accept",
        "madbyf.security.cors.exposed-headers=Authorization",
        "madbyf.security.cors.allow-credentials=true",
        "madbyf.security.cors.max-age=3600",
        "madbyf.security.resource.claims.account-id-claim=accountId",
        "madbyf.security.resource.claims.tenant-id-claim=tenantId"
})
class SecurityConfigTest {

    private static final String VALID_TOKEN = "valid-token";
    private static final String MINIMAL_TOKEN = "minimal-token";

    @Autowired
    MockMvc mockMvc;

    @Autowired
    MadbyfJwtAuthenticationConverter jwtAuthenticationConverter;

    @Autowired
    CorsProperties corsProperties;

    @TestConfiguration(proxyBeanMethods = false)
    @EnableMethodSecurity
    static class TestBeans {

        @Bean
        JwtDecoder jwtDecoder() {
            return token -> {
                Instant now = Instant.now();
                if (VALID_TOKEN.equals(token)) {
                    return Jwt.withTokenValue(token)
                            .header("alg", "none")
                            .issuedAt(now)
                            .expiresAt(now.plusSeconds(60))
                            .subject("profile-123")
                            .claim("accountId", "account-456")
                            .claim("tenantId", "tenant-789")
                            .claim("scope", List.of("orders.read", "profile"))
                            .build();
                }
                if (MINIMAL_TOKEN.equals(token)) {
                    return Jwt.withTokenValue(token)
                            .header("alg", "none")
                            .issuedAt(now)
                            .expiresAt(now.plusSeconds(60))
                            .subject("profile-999")
                            .claim("scope", List.of("profile"))
                            .build();
                }
                throw new BadJwtException("Invalid bearer token");
            };
        }
    }

    @RestController
    @RequestMapping("/api/{version}/test")
    static class TestController {

        @GetMapping(path = "/me", version = "1.0")
        Map<String, Object> me(
                @AuthenticationPrincipal AuthenticatedPrincipal principal,
                HttpServletRequest request) {
            MadbyfPrincipal madbyfPrincipal = (MadbyfPrincipal) principal;
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("userId", madbyfPrincipal.userId());
            body.put("accountId", madbyfPrincipal.accountId());
            body.put("tenantId", madbyfPrincipal.tenantId());
            body.put("authorities", madbyfPrincipal.authorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .sorted()
                    .toList());
            body.put("sessionCreated", request.getSession(false) != null);
            return body;
        }

        @GetMapping(path = "/admin", version = "1.0")
        @PreAuthorize("hasAuthority('SCOPE_admin')")
        String admin() {
            return "admin";
        }
    }

    @Test
    void unauthenticatedRequestReturnsJson401() throws Exception {
        mockMvc.perform(get("/api/1.0/test/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
                .andExpect(header().doesNotExist(HttpHeaders.LOCATION))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.message").value("Authentication is required"));
    }

    @Test
    void invalidBearerTokenReturnsJson401() throws Exception {
        mockMvc.perform(get("/api/1.0/test/me").header(HttpHeaders.AUTHORIZATION, "Bearer invalid-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
                .andExpect(jsonPath("$.error").value("Unauthorized"));
    }

    @Test
    void validBearerTokenAuthenticatesAndMapsMadbyfPrincipal() throws Exception {
        mockMvc.perform(get("/api/1.0/test/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + VALID_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value("profile-123"))
                .andExpect(jsonPath("$.accountId").value("account-456"))
                .andExpect(jsonPath("$.tenantId").value("tenant-789"))
                .andExpect(jsonPath("$.authorities", containsInAnyOrder("SCOPE_orders.read", "SCOPE_profile")))
                .andExpect(jsonPath("$.sessionCreated").value(false))
                .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE));
    }

    @Test
    void tokenWithoutOptionalIdentityClaimsLeavesThemEmpty() throws Exception {
        mockMvc.perform(get("/api/1.0/test/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + MINIMAL_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value("profile-999"))
                .andExpect(jsonPath("$.accountId").value(nullValue()))
                .andExpect(jsonPath("$.tenantId").value(nullValue()))
                .andExpect(jsonPath("$.authorities", hasSize(1)))
                .andExpect(jsonPath("$.authorities[0]").value("SCOPE_profile"));
    }

    @Test
    void authenticatedButForbiddenRequestReturnsJson403() throws Exception {
        mockMvc.perform(get("/api/1.0/test/admin").header(HttpHeaders.AUTHORIZATION, "Bearer " + VALID_TOKEN))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("Forbidden"))
                .andExpect(jsonPath("$.message").value("Access is denied"));
    }

    @Test
    void converterBuildsMadbyfPrincipalAndAuthtokenAuthorities() {
        Jwt jwt = Jwt.withTokenValue(VALID_TOKEN)
                .header("alg", "none")
                .subject("profile-123")
                .claim("accountId", "account-456")
                .claim("tenantId", "tenant-789")
                .claim("scope", List.of("orders.read"))
                .build();

        var token = jwtAuthenticationConverter.convert(jwt);

        assertThat(token).isInstanceOf(JwtAuthenticationToken.class);
        assertThat(token.getPrincipal()).isInstanceOf(MadbyfPrincipal.class);
        MadbyfPrincipal principal = (MadbyfPrincipal) token.getPrincipal();
        assertThat(principal.userId()).isEqualTo("profile-123");
        assertThat(principal.accountId()).isEqualTo("account-456");
        assertThat(principal.tenantId()).isEqualTo("tenant-789");
        assertThat(principal.getName()).isEqualTo("profile-123");
        assertThat(principal.authorities())
                .extracting(GrantedAuthority::getAuthority)
                .containsExactly("SCOPE_orders.read");
        assertThat(token.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .containsExactly("SCOPE_orders.read");
        assertThat(((JwtAuthenticationToken) token).getToken()).isSameAs(jwt);
    }

    @Test
    void corsPreflightUsesConfiguredSettings() throws Exception {
        mockMvc.perform(options("/api/1.0/test/me")
                        .header(HttpHeaders.ORIGIN, "https://app.example.test")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "Authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "https://app.example.test"))
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS, "true"))
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS, containsString("GET")));
    }

    @Test
    void corsRejectsUnconfiguredOrigin() throws Exception {
        mockMvc.perform(options("/api/1.0/test/me")
                        .header(HttpHeaders.ORIGIN, "https://other.example.test")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isForbidden());
    }

    @Test
    void corsPropertiesAreBoundFromConfiguration() {
        assertThat(corsProperties.allowedOrigins()).containsExactly("https://app.example.test");
        assertThat(corsProperties.allowedMethods()).contains("GET", "OPTIONS");
        assertThat(corsProperties.allowedHeaders()).contains("Authorization");
        assertThat(corsProperties.exposedHeaders()).containsExactly("Authorization");
        assertThat(corsProperties.allowCredentials()).isTrue();
        assertThat(corsProperties.maxAge()).isEqualTo(3600);
    }

    @Test
    void loginLogoutAndOAuth2LoginEndpointsAreNotExposed() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().doesNotExist(HttpHeaders.LOCATION))
                .andExpect(content().string(containsString("\"error\":\"Unauthorized\"")));

        mockMvc.perform(post("/logout"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().doesNotExist(HttpHeaders.LOCATION));

        mockMvc.perform(get("/oauth2/authorization/test"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().doesNotExist(HttpHeaders.LOCATION));
    }

    @Test
    void httpBasicAuthenticationIsNotAccepted() throws Exception {
        mockMvc.perform(get("/api/1.0/test/me").header(HttpHeaders.AUTHORIZATION, "Basic dXNlcjpwYXNzd29yZA=="))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
                .andExpect(jsonPath("$.error").value("Unauthorized"));
    }
}
