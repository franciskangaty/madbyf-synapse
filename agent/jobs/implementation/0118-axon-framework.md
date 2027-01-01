# 0118 Axon framework and audit history: implementation

## Done
- Created `shared`, `axon` and `config` Modulith modules and packages with `scripts/module.sh` (`shared/audit`,
  `shared/security`, `shared/saga`, `axon/metadata`, `axon/audit`, `axon/audit/history`, `axon/replay`,
  `axon/endpoint`, `config/axon`, `config/jpa`, `config/cache`).
- Added shared audit keys/context/enums, `AuditedEntity`, `Policy`/`PublicEndpoint` and `SagaCommandSender` with
  deterministic saga request ids, bounded transient retries and SAGA actor/initiator metadata.
- Added Spring Security audit context builder/filter, command/query dispatch interceptors, fail-closed command
  dispatch (`AUDIT_CONTEXT_MISSING`), command handler re-check and structured `audit.command` warn logging without
  IP, correlation data provider, trusted-proxy IP resolution and client override protection.
- Added Log4j aggregate/command critical error interceptor that writes a Log4j error entry and rethrows the
  original exception where possible.
- Added Axon event-store audit reader and `QueryGateway` query handler; read-only audit endpoints with
  `@Policy("audit:read")` and temporary `@PreAuthorize("hasAuthority('SCOPE_audit.read')")` guards marked TODO
  (scope checks may change; `@Policy` may be the only remaining guard in the future).
- Added owner-directed `AuditHistoryEntity`, `audit_history` table migration proposal, repository, replayable
  `@AllowReplay` `AuditHistoryProjection`, cached query service and read endpoints. There is no event-sourced
  `AuditAggregate`.
- Added replay status/control endpoints with `@Policy("axon:replay")` and temporary
  `@PreAuthorize("hasAuthority('SCOPE_axon.replay')")` guards, using Axon `StreamingEventProcessor` reset APIs and
  replayability checks.
- Added Spring caching with `@EnableCaching` and `ConcurrentMapCacheManager` (`auditHistory` cache, eviction on
  projection updates/replay).
- Added JPA auditing wiring (`@EnableJpaAuditing`) with Axon unit-of-work auditor and event-timestamp date provider.
- Added protected-file proposals under `agent/workspace/0118-axon-framework/proposed/` for
  `application-axon.yaml`, Axon JPA table migration `V1__axon_tables.sql` and `V2__audit_history.sql`.
- Added tests covering metadata builder, dispatch/handler/query interceptors, correlation, fail-closed behavior,
  saga sender, audit reader, history projection/caching, JPA providers, replay service, endpoint annotations and
  Modulith verification.

## Differences from the plan
- The audit history exception is recorded in `agent/decisions/0001-audit-history-exception.md`.
- Protected files remain proposals under `agent/workspace/0118-axon-framework/proposed/` for owner application.
- `application-axon.yaml` proposal selects Axon `jackson3` serializers because Boot 4 provides Jackson 3 on the
  main classpath; the current protected file still has `jackson` until the owner applies the proposal.
- Existing `SecurityConfigTest` was preserved unchanged; new controllers are conditional on their Axon beans so
  `@WebMvcTest` security slices remain green.

## Not done or not tested
- `mvn verify` with the full boot context and real Postgres could not run in this environment because Vault and
  Postgres are not running and no protobuf sources exist; tests were run with `-Dprotobuf.skip=true` and the
  existing `AssetApplicationTests` context test was not run.
- Migration SQL validation against a live Postgres schema was not run; proposals are ready for review/application.
