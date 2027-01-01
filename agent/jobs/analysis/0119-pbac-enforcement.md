# 0119 Centralized PBAC enforcement adapter: analysis

## Scope
`madbyf-synapse` is a policy enforcement point (PEP) only. All PBAC policy definitions, settings, roles, permissions,
assignments, hierarchy, ownership rules, evaluation and decision auditing live exclusively in `madbyf-auth`. This
job adds the thin PEP that recognizes `@Policy`, collects authenticated identity/resource context and calls the
central authorization decision interface using the existing Spring Security Method Security facilities.

The branch builds on local `feature/0118-axon-framework` (which added `shared/security/Policy.java`, audit metadata
and `config/axon/AxonMethodSecurityConfiguration`). The provider work is tracked in
`madbyf-auth/agent/jobs/plans/0119-pbac-method-security.md`.

## Current state
- Existing `shared/security/Policy.java` has only `String value()` and method target; it is not enforced by any
  `AuthorizationManager`; temporary `@PreAuthorize` scope guards exist on audit/replay endpoints from 0118.
- `config/axon/AxonMethodSecurityConfiguration` enables method security for `@PreAuthorize`; resource services have
  stateless JWT resource-server config with `MadbyfPrincipal` (`userId`, `accountId`, `tenantId`), authorities and
  JSON 401/403 handlers.
- Spring Boot 4.1.3 / Spring Security 7.1.3 provide native `AuthorizationManager<MethodInvocation>` and
  `AuthorizationAdvisor`; `spring-boot-starter-grpc-client`/server/test and the protobuf plugin are present.
- Resource services do not have `spring-boot-starter-security-oauth2-client` on the compile classpath; this is needed
  for standard OAuth2 client-credentials service tokens or requires a custom token provider.
- No PBAC tables, policy evaluator, policy module, role hierarchy, or internal decision client exist here; none may be
  added.

## Risks and constraints
- Protected paths: `pom.xml`, `application*.yaml`, migrations and `**/config/*Security*` must be proposed via
  `agent/workspace/0119-pbac-enforcement/proposed/`, not edited directly.
- Decisions must fail closed on DENY, INDETERMINATE, missing policy, timeout, transport error, malformed response,
  missing/invalid authentication and missing scope.
- `@PreAuthorize` must remain independently enforceable and both annotations must pass when both are present.
- Resource identity/tenant cannot be trusted from arbitrary client headers; delegated user token must be validated
  at auth, and resource service must not make authorization decisions from local policy data.
- No decision cache; no Redis; no local policy tables/evaluator.

## Direction
- Extend `shared/security` annotation/contract types and add `config/authorization` PEP classes implementing
  `PolicyAuthorizationManager` as an `AuthorizationAdvisor` ordered after `@PreAuthorize`.
- Add a gRPC client adapter using the provider contract pinned from `madbyf-auth`, OAuth2 client-credentials service
  authentication with `policy.evaluate`, forwarded user bearer token metadata, correlation id, per-call deadline and
  fail-closed response mapping.
- Add strongly validated `madbyf.security.authorization.*` properties, startup validation and JSON `problem+json`
  error mapping; set `policyId`/`policyDecisionId` request attributes after ALLOW for the existing Axon audit metadata.
- Add unit/slice tests using a fake/in-process decision client; no policy data or evaluator in this repo.
