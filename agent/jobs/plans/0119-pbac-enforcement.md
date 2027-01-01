# 0119 Centralized PBAC enforcement adapter: plan (revision 1)

## Goal
Add a thin, reusable Policy Enforcement Point (PEP) to `madbyf-synapse` that enforces `@Policy` through native Spring
Security Method Security and obtains authoritative decisions from `madbyf-auth` over a secured gRPC authorization
decision interface. `madbyf-synapse` must not create policy tables, policy definitions/evaluators, role hierarchies or
local PBAC rules.

## Analysis summary
- `madbyf-synapse` currently has only the minimal 0118 `@Policy` annotation, audit metadata/Axon modules, stateless
  OAuth2 resource-server JWT configuration (`MadbyfPrincipal` with `userId`, `accountId`, `tenantId`), JSON 401/403
  handlers and gRPC starters/plugin. It has no PEP integration, no service token provider and no internal HTTP/gRPC
  policy client.
- Central PBAC provider implementation is planned in `madbyf-auth` job `0119-pbac-method-security`; this job depends
  on its provider contract and approval. No policy logic will be duplicated here.
- Existing protected paths require POM/YAML proposals; no policy database is added to this service.

## Proposed adapter design
1. `shared/security` contract: extend `Policy` (`value`, optional `scopes`, method/class targets), add
   `@PolicyResource` / `@PolicyAttribute`, shared `PolicyDecision` enum (ALLOW/DENY/INDETERMINATE),
   `PolicyEvaluationRequest`/`PolicyEvaluationResult` and `PolicyDecisionClient` interface. No evaluation logic.
2. `PolicyAuthorizationManager` implements `AuthorizationManager<MethodInvocation>`:
   - resolves `@Policy` with method-over-class precedence;
   - requires authenticated non-anonymous principal and local scope check when configured;
   - extracts `userId`, `accountId`, `tenantId`, authorities/scopes from the Spring Security authentication and the
     delegated raw user JWT for auth validation;
   - extracts selected resource id/attribute parameters via annotations only, sanitized/capped, never secrets;
   - sends correlation id and configured service id;
   - only `ALLOW` yields an allow decision; DENY, INDETERMINATE, timeout, exception, unavailable auth service,
     malformed response and missing policy all deny;
   - sets request attributes `madbyf.audit.policyId` / `madbyf.audit.policyDecisionId` only after allowed decision
     for 0118 audit metadata propagation.
3. Native method security: `@EnableMethodSecurity(proxyTargetClass = true)`, an `AuthorizationAdvisor` /
   `AuthorizationManagerBeforeMethodInterceptor` registered for `@Policy`, ordered after `@PreAuthorize` so both are
   independently enforceable and both must pass. No custom method interceptor framework.
4. Remote client: gRPC client generated from the provider-owned protobuf contract pinned in
   `src/main/proto/madbyf/auth/authorization/v1/authorization_decision.proto`; Spring gRPC managed channel target +
   per-call deadline from properties; OAuth2 client-credentials service token with scope `policy.evaluate` and
   delegated user bearer token in gRPC metadata; correlation id propagation; structured logging/observability;
   fail-closed status mapping.
5. Configuration: `@Validated @ConfigurationProperties("madbyf.security.authorization")` with fail-closed validation;
   startup validator rejects `fail-closed=false`, missing remote target in remote mode, invalid timeouts, disabled
   scope enforcement when `@Policy(scopes=...)` is present, and unproxyable `@Policy` methods/classes. No policy
   definitions or bypass flags in YAML; no decision cache.
6. Error handling: method-security denial maps to JSON `application/problem+json` 403 with stable codes
   (`SCOPE_REQUIRED`, `POLICY_DENIED`, `POLICY_INDETERMINATE`, `AUTHORIZATION_UNAVAILABLE`); missing/invalid token
   stays 401 from existing resource-server JSON handlers; no login redirects.

## File plan (`madbyf-synapse`)
| Action (ADD/MODIFY/DELETE/PROPOSE) | Path | Why |
|---|---|---|
| MODIFY | `src/main/java/com/madbyf/asset/shared/security/Policy.java` | Extend runtime method/class annotation and optional scopes; remove TODO. |
| ADD | `src/main/java/com/madbyf/asset/shared/security/PolicyResource.java` | Resource identifier parameter marker, no SpEL. |
| ADD | `src/main/java/com/madbyf/asset/shared/security/PolicyAttribute.java` | Selected context attribute parameter marker. |
| ADD | `src/main/java/com/madbyf/asset/shared/security/PolicyDecision.java` | ALLOW/DENY/INDETERMINATE shared contract enum. |
| ADD | `src/main/java/com/madbyf/asset/shared/security/PolicyEvaluationRequest.java` | Immutable evaluation request contract. |
| ADD | `src/main/java/com/madbyf/asset/shared/security/PolicyEvaluationResult.java` | Decision/policy id/decision id/reason response contract. |
| ADD | `src/main/java/com/madbyf/asset/shared/security/PolicyDecisionClient.java` | PEP-to-PDP client interface. |
| ADD | `src/main/proto/madbyf/auth/authorization/v1/authorization_decision.proto` | Pinned provider gRPC contract copy (version documented). |
| ADD | `src/main/java/com/madbyf/asset/config/authorization/package-info.java` | `module.sh add-package config authorization`. |
| ADD | `src/main/java/com/madbyf/asset/config/authorization/AuthorizationProperties.java` | Validated `madbyf.security.authorization` properties. |
| ADD | `src/main/java/com/madbyf/asset/config/authorization/PolicyAuthorizationManager.java` | Native Spring Security PEP manager. |
| ADD | `src/main/java/com/madbyf/asset/config/authorization/PolicyAnnotationResolver.java` | Method/class precedence, resource/context extraction. |
| ADD | `src/main/java/com/madbyf/asset/config/authorization/PolicyPointcut.java` | Annotation pointcut for `@Policy`. |
| ADD | `src/main/java/com/madbyf/asset/config/authorization/PolicyMethodSecurityConfiguration.java` | `@EnableMethodSecurity`, policy advisor ordering. |
| ADD | `src/main/java/com/madbyf/asset/config/authorization/PolicyMethodSecurityValidator.java` | Startup validation/fail-closed checks. |
| ADD | `src/main/java/com/madbyf/asset/config/authorization/GrpcPolicyDecisionClient.java` | Remote gRPC client, deadlines, fail-closed mapping. |
| ADD | `src/main/java/com/madbyf/asset/config/authorization/ServiceTokenProvider.java` | OAuth2 client-credentials service token provider/refresh. |
| ADD | `src/main/java/com/madbyf/asset/config/authorization/GrpcAuthorizationMetadataInterceptor.java` | Service token, delegated user token and correlation metadata propagation. |
| ADD | `src/main/java/com/madbyf/asset/config/authorization/PolicyExceptionHandler.java` | Standardized problem+json 403 mapping for method-security denials. |
| ADD | `src/test/java/com/madbyf/asset/config/authorization/*.java` | Annotation/precedence, ALLOW/DENY/INDETERMINATE/timeout/invalid response, `@PreAuthorize` combined, scope, resource context, gRPC metadata/timeout, proxyability validator tests. |
| ADD | `src/test/java/com/madbyf/asset/config/authorization/PolicyEndpointTests.java` | WebMvc slice tests for 401/403 JSON and combined annotations. |
| PROPOSE | `pom.xml` | Add `spring-boot-starter-security-oauth2-client` for OAuth2 client-credentials service token support (copy to `agent/workspace/0119-pbac-enforcement/proposed/pom.xml`). |
| PROPOSE | `src/main/resources/application-security-resource.yaml` | Add `madbyf.security.authorization.*` fail-closed remote settings, OAuth2 client registration/provider placeholders (secret from Vault), gRPC target/timeouts; no policy data. |
| ADD | `agent/jobs/analysis/0119-pbac-enforcement.md`, `agent/jobs/plans/0119-pbac-enforcement.md` | This analysis and plan. |
| MODIFY | `agent/jobs/lists/0001-setup.md` | Record 0119 planned/implemented status. |

## Tests (one per acceptance check)
- [ ] Given `@Policy` on method/class, when resolver runs, then method-level overrides class-level and missing/
      ambiguous values are rejected without side effects.
- [ ] Given `@PolicyResource`/`@PolicyAttribute` parameters, when invoked, then exact values are transmitted and
      secrets/large/unselected arguments are never sent or logged.
- [ ] Given valid authenticated user token + required local scope, when central PDP returns ALLOW, then method
      executes and decision id/policy id are available for audit metadata.
- [ ] Given DENY or INDETERMINATE, when central PDP responds, then method does not execute and 403 problem+json is
      produced.
- [ ] Given timeout, unavailable service, transport error, malformed/missing response or missing policy, when
      authorization runs, then method does not execute and fail-closed error is returned.
- [ ] Given authenticated user without required scope, when @Policy(scopes) is evaluated, then denied locally before
      remote call (403 SCOPE_REQUIRED); valid scope alone never grants DB permission.
- [ ] Given `@PreAuthorize` and `@Policy` together, when either denies, then both combinations deny and execution
      does not occur; when both allow, execution occurs.
- [ ] Given startup validation, when `@Policy` is on private/static/final/unproxyable targets or security config
      invalid, then startup fails closed with clear message.
- [ ] Given missing/invalid bearer token, when request hits endpoint, then existing JSON 401 response is returned and
      no login redirect occurs.
- [ ] Given gRPC client call, when inspection occurs, then service client-credentials token (`SCOPE_policy.evaluate`),
      delegated user token, correlation id and deadline are sent; auth status errors map to fail-closed denials.
- [ ] Module verification passes with no policy module/tables/evaluator added.

## Out of scope
- Any PBAC policy definitions, settings, roles, permissions, assignments, hierarchy, evaluator, policy tables or
  administrative policy endpoints in this service.
- Local decision caching, Redis/Caffeine introduction, new microservice, new shared module, or changes to other
  services outside approved provider contract.
- Editing protected paths directly; all POM/YAML changes are proposals.

## Open questions
1. Provider contract and service-to-service auth mechanism must be approved in `madbyf-auth` job 0119 (gRPC with
   OAuth2 client-credentials service token + delegated user bearer token proposed). Confirm same mechanism here.
2. Pinned proto copy under `src/main/proto` (recommended given no contract artifact infrastructure) vs approved
   versioned contract artifact.
3. Confirm `@Policy(value, scopes=...)` + `@PolicyResource`/`@PolicyAttribute` API and whether scope requirements
   should live in `@Policy.scopes` or only in central policy definitions/`@PreAuthorize`.
4. Confirm protected-file proposals for `pom.xml` (OAuth2 client starter) and `application-security-resource.yaml`
   are applied by the owner; no policy data/disable flags are allowed in YAML.
5. Confirm JSON `problem+json` 403 error mapping via `@RestControllerAdvice` for method-security denials while keeping
   existing filter-level 401/403 handlers.
