# 0101 config: security: implementation

## Done
- Stateless resource-server security: JWT bearer tokens only, with no form login, OTT login, HTTP Basic, OAuth2 login, session authentication or login/logout endpoints.
- JWK Set/issuer/audience validation comes from standard `spring.security.oauth2.resourceserver.jwt.*` properties and the Boot `JwtDecoder`.
- `MadbyfJwtAuthenticationConverter` maps JWT `sub` to the principal `userId`, carries optional `accountId`/`tenantId`, and uses `JwtGrantedAuthoritiesConverter`.
- JSON 401/403 handlers and configurable CORS are wired through `SecurityConfig`, `ClaimsProperties` and `CorsProperties`; `application-security-resource.yaml` contains the settings.
- Files: 
- `src/main/java/com/madbyf/synapse/config/security/` (`SecurityConfig`, `MadbyfJwtAuthenticationConverter`, `MadbyfPrincipal`, `ClaimsProperties`, `CorsProperties`, JSON handlers)
- `src/main/resources/application-security-resource.yaml`
- `src/test/java/com/madbyf/synapse/config/security/SecurityConfigTest.java`
- `SecurityConfigTest` passed with the targeted Maven run.

## Differences from the plan
- Implemented uniformly and merged into `test` before the job documentation was written. No pre-implementation plan artifacts were recorded; the owner accepted the previous implementation because the tests passed.
- No `ObjectMapper` configuration/bean, Redis dependency, duplicated PBAC engine or unrelated module changes were added.

## Not done or not tested
- Only the targeted `SecurityConfigTest` run is recorded for this job; full `mvn verify` was not rerun.
