# 0118 Axon framework and audit history: plan (revision 1)

## Goal
Implement the full Axon Framework integration for the Madbyf Spring services, starting in `madbyf-synapse` and then
rolling out to all 11 services: `asset`, `auth`, `estate`, `finance`, `health`, `inventory`, `marketing`, `search`,
`sis`, `storage`, `synapse`.

The implementation includes:
- `module.sh`-generated `shared`, `axon` and `config` modules with the planned package trees.
- Audit metadata context derived from Spring Security and HTTP requests for every endpoint call, propagated through
  commands, queries, events and correlation data, with fail-closed command dispatch.
- Default JPA audit columns on read models through `AuditedEntity`, `@EnableJpaAuditing`, an Axon unit-of-work
  auditor and event-timestamp date provider.
- Owner-directed `AuditHistoryEntity`, `audit_history` table, replayable audit history projection and repository,
  plus a migration and Axon JPA table migration.
- Read-only technical audit endpoints through Axon's event-store API and the query gateway.
- Replay status/control endpoints backed by Axon `StreamingEventProcessor` reset APIs and annotation checks.
- Spring caching (`@EnableCaching`, `ConcurrentMapCacheManager`, cached audit history reads with eviction).
- Log4j-based aggregate/command error logging that rethrows exceptions.
- Temporary method-security scope checks (`SCOPE_audit.read`, `SCOPE_axon.replay`) alongside `@Policy` annotations
  with a TODO noting that policy evaluation does not exist yet.
- Unit/slice tests in `madbyf-synapse`; then replication of the verified implementation to the other 10 services.

This plan consolidates the already-listed split jobs 0108-0110 and 0113-0117 into one owner-directed rollout. The
existing list entries remain for traceability and will be marked implemented as part of the job bookkeeping once
the rollout is complete.

## Analysis summary
- All services already contain Axon 4.13.0 dependencies and minimal Axon YAML, but no Axon modules, tables, metadata
  wiring, audit history, replay endpoints, caching or aggregate error logging.
- `config/security` already exists in every service, so creating the `config` module requires a temporary move of
  the existing `config` directory while `module.sh new config` generates its `package-info.java`.
- Axon 4.13 JPA autoconfiguration expects Flyway tables for event, snapshot, token, saga, association and dead-letter
  entities because JPA uses `ddl-auto: validate`.
- Spring's cache abstraction and Log4j API are already on the compile classpath; no `pom.xml` change is required.
- The audit history table is an explicit owner-directed exception to the central standard's "no audit index table"
  rule. This will be recorded in the service decisions and implementation summary without editing `madbyf-ai`.
- `madbyf-auth` uses the authorization-server security model; shared metadata building must work from generic
  Spring Security `Authentication` claims/principal details.

## File plan (for `madbyf-synapse` first)
| Action (ADD/MODIFY/DELETE/PROPOSE) | Path | Why |
|---|---|---|
| ADD | `src/main/java/com/madbyf/synapse/shared/package-info.java` | `module.sh new shared` module descriptor (open module). |
| ADD | `src/main/java/com/madbyf/synapse/shared/audit/package-info.java` | `module.sh add-package shared audit`. |
| ADD | `src/main/java/com/madbyf/synapse/shared/audit/AuditKeys.java` | Fixed versioned metadata key constants. |
| ADD | `src/main/java/com/madbyf/synapse/shared/audit/AuditContext.java` | Immutable audit context type. |
| ADD | `src/main/java/com/madbyf/synapse/shared/audit/AuditChannel.java` | `API`, `UI`, `SAGA`, `SCHEDULER`, `KAFKA`, `SECURITY`, `SETUP` channel enum. |
| ADD | `src/main/java/com/madbyf/synapse/shared/audit/ActorType.java` | Fixed actor-type enum. |
| ADD | `src/main/java/com/madbyf/synapse/shared/audit/AuditContextMissingException.java` | Fail-closed command dispatch exception with code `AUDIT_CONTEXT_MISSING`. |
| ADD | `src/main/java/com/madbyf/synapse/shared/audit/AuditedEntity.java` | JPA/Spring-Data-only mapped superclass with `createdAt/By`, `lastModifiedAt/By`, `deletedAt/By`, `@Version`, `Persistable` and `markDeleted()`. |
| ADD | `src/main/java/com/madbyf/synapse/shared/security/package-info.java` | `module.sh add-package shared security`. |
| ADD | `src/main/java/com/madbyf/synapse/shared/security/Policy.java` | Endpoint policy annotation with TODO about evaluation not yet existing. |
| ADD | `src/main/java/com/madbyf/synapse/shared/security/PublicEndpoint.java` | Explicit public endpoint marker. |
| ADD | `src/main/java/com/madbyf/synapse/shared/saga/package-info.java` | `module.sh add-package shared saga`. |
| ADD | `src/main/java/com/madbyf/synapse/shared/saga/SagaCommandSender.java` | Saga command dispatch with `SAGA` actor, `source`, `initiatorId`, deterministic request ids `<processId>:<step>` / `:compensate`, bounded transient retries, no retry on rejection. |
| ADD | `src/main/java/com/madbyf/synapse/axon/package-info.java` | `module.sh new axon` module descriptor (open module, depends on `shared`). |
| ADD | `src/main/java/com/madbyf/synapse/axon/metadata/package-info.java` | `module.sh add-package axon metadata`. |
| ADD | `src/main/java/com/madbyf/synapse/axon/metadata/AuditContextBuilder.java` | Interface for building the immutable per-request audit context. |
| ADD | `src/main/java/com/madbyf/synapse/axon/metadata/SpringSecurityAuditContextBuilder.java` | Builds context from Spring Security `Authentication`/JWT claims, request timestamp/trace/IP/user agent, validated `Idempotency-Key` and configured service/app version; rejects untrusted client overrides. |
| ADD | `src/main/java/com/madbyf/synapse/axon/metadata/AuditContextHolder.java` | Request/thread-local holder used by dispatch interceptors. |
| ADD | `src/main/java/com/madbyf/synapse/axon/metadata/AuditContextFilter.java` | Servlet filter that builds/clears audit context for endpoint requests and trusted-proxy IP resolution. |
| ADD | `src/main/java/com/madbyf/synapse/axon/metadata/AuditMetadataSanitizer.java` | Value sanitization/length caps and known-key filtering. |
| ADD | `src/main/java/com/madbyf/synapse/axon/metadata/CommandAuditDispatchInterceptor.java` | Command dispatch interceptor that stamps required keys and fails closed when no context/system actor exists. |
| ADD | `src/main/java/com/madbyf/synapse/axon/metadata/CommandAuditHandlerInterceptor.java` | Command handler interceptor that re-checks required keys, logs one structured `audit.command` warn line on rejection/failure with no IP. |
| ADD | `src/main/java/com/madbyf/synapse/axon/metadata/QueryAuditDispatchInterceptor.java` | Query dispatch interceptor stamping the same correlation/actor keys. |
| ADD | `src/main/java/com/madbyf/synapse/axon/metadata/AuditCorrelationDataProvider.java` | Copies audit keys from command/event metadata onto produced events and preserves `correlationId`/`traceId`. |
| ADD | `src/main/java/com/madbyf/synapse/axon/metadata/AuditMetadataProperties.java` | Configurable service/app version and trusted proxy settings. |
| ADD | `src/main/java/com/madbyf/synapse/axon/audit/package-info.java` | `module.sh add-package axon audit`. |
| ADD | `src/main/java/com/madbyf/synapse/axon/audit/AuditReader.java` | Interface for reading one aggregate's events through Axon's `EventStore`. |
| ADD | `src/main/java/com/madbyf/synapse/axon/audit/AxonAuditReader.java` | Implementation using `EventStore.readEvents(aggregateId, firstSequence)`; no SQL on event tables; caps/pages results. |
| ADD | `src/main/java/com/madbyf/synapse/axon/audit/AuditQuery.java` | Query records for audit event and audit history reads. |
| ADD | `src/main/java/com/madbyf/synapse/axon/audit/AuditQueryHandler.java` | Query handler used by endpoints through `QueryGateway`. |
| ADD | `src/main/java/com/madbyf/synapse/axon/audit/AuditEventView.java` | Read-only audit event DTO exposing known metadata keys, no payload. |
| ADD | `src/main/java/com/madbyf/synapse/axon/audit/history/package-info.java` | `module.sh add-package axon audit/history`. |
| ADD | `src/main/java/com/madbyf/synapse/axon/audit/history/AuditHistoryEntity.java` | Owner-directed JPA history entity/read model for event audit metadata and timestamps; no payload; extends `AuditedEntity`. |
| ADD | `src/main/java/com/madbyf/synapse/axon/audit/history/AuditHistoryRepository.java` | Spring Data JPA repository for audit history. |
| ADD | `src/main/java/com/madbyf/synapse/axon/audit/history/AuditHistoryProjection.java` | Replayable projection (`@AllowReplay`) handling any domain event generically, idempotent by event id, evicts audit history cache; no event-sourced `AuditAggregate`. |
| ADD | `src/main/java/com/madbyf/synapse/axon/audit/history/AuditHistoryQueryService.java` | Read service with `@Cacheable` queries and response mapping. |
| ADD | `src/main/java/com/madbyf/synapse/axon/audit/history/AuditHistoryView.java` | DTO for history responses. |
| ADD | `src/main/java/com/madbyf/synapse/axon/replay/package-info.java` | `module.sh add-package axon replay`. |
| ADD | `src/main/java/com/madbyf/synapse/axon/replay/ReplayableProcessor.java` | Value describing processor name, replay support, status and annotation eligibility. |
| ADD | `src/main/java/com/madbyf/synapse/axon/replay/ReplayService.java` | Discovers `StreamingEventProcessor`s through `EventProcessingConfiguration`, checks replay safety annotations, exposes status and resets tokens for replayable processors. |
| ADD | `src/main/java/com/madbyf/synapse/axon/replay/ReplayStatusView.java` | Replay status DTO. |
| ADD | `src/main/java/com/madbyf/synapse/axon/replay/ReplayUnavailableException.java` | Rejected reset/status exception for non-replayable or unavailable processors. |
| ADD | `src/main/java/com/madbyf/synapse/axon/endpoint/package-info.java` | `module.sh add-package axon endpoint`. |
| ADD | `src/main/java/com/madbyf/synapse/axon/endpoint/AuditController.java` | Read-only audit endpoints under `/api/{version}/audit` with `@Policy("audit:read")` and temporary `@PreAuthorize("hasAuthority('SCOPE_audit.read')")`; TODO policy evaluation. |
| ADD | `src/main/java/com/madbyf/synapse/axon/endpoint/ReplayController.java` | Replay list/status/reset endpoints under `/api/{version}/replay` with `@Policy("axon:replay")` and temporary `@PreAuthorize("hasAuthority('SCOPE_axon.replay')")`; TODO policy evaluation. |
| ADD | `src/main/java/com/madbyf/synapse/axon/endpoint/AxonExceptionHandler.java` | Maps audit/replay exceptions to problem responses without leaking sensitive metadata. |
| ADD | `src/main/java/com/madbyf/synapse/config/package-info.java` | `module.sh new config` generated descriptor after temporary move of existing `config/` contents; closed module. |
| ADD | `src/main/java/com/madbyf/synapse/config/axon/package-info.java` | `module.sh add-package config axon`. |
| ADD | `src/main/java/com/madbyf/synapse/config/axon/AxonAuditConfiguration.java` | Registers audit context filter/builder, command dispatch/handler interceptors, query dispatch interceptor and correlation data provider. |
| ADD | `src/main/java/com/madbyf/synapse/config/axon/AxonErrorLoggingConfiguration.java` | Registers Log4j aggregate/command error logging interceptor that rethrows. |
| ADD | `src/main/java/com/madbyf/synapse/config/axon/AxonMethodSecurityConfiguration.java` | `@EnableMethodSecurity` so temporary `@PreAuthorize` scope checks work without modifying protected security config. |
| ADD | `src/main/java/com/madbyf/synapse/config/jpa/package-info.java` | `module.sh add-package config jpa`. |
| ADD | `src/main/java/com/madbyf/synapse/config/jpa/JpaAuditingConfiguration.java` | `@EnableJpaAuditing` wiring auditor/date provider names. |
| ADD | `src/main/java/com/madbyf/synapse/axon/audit/AxonAuditAuditorAware.java` | `AuditorAware<String>` reading `actorId` from current Axon event/command metadata. |
| ADD | `src/main/java/com/madbyf/synapse/axon/audit/AxonAuditDateTimeProvider.java` | `DateTimeProvider` returning current event timestamp from Axon unit of work. |
| ADD | `src/main/java/com/madbyf/synapse/config/cache/package-info.java` | `module.sh add-package config cache`. |
| ADD | `src/main/java/com/madbyf/synapse/config/cache/CacheConfiguration.java` | `@EnableCaching` and `ConcurrentMapCacheManager` bean; no external cache dependency. |
| ADD | `src/test/java/com/madbyf/synapse/axon/...` | Unit and slice tests mirroring the new metadata/audit/history/replay/endpoint packages. |
| ADD | `src/test/java/com/madbyf/synapse/config/...` | Tests for JPA auditing providers, caching and module boundaries. |
| PROPOSE | `src/main/resources/application-axon.yaml` | Complete Axon configuration: Axon Server disabled, Jackson 3 serializer selection after boot-context verification, processor/token/saga/DLQ settings and comments for replay control; copied via `agent/workspace/0118-axon-framework/proposed/...` for owner application. |
| PROPOSE | `src/main/resources/db/migration/views/V1__axon_tables.sql` | Flyway migration for Axon 4.13 JPA tables/indexes used by event storage, snapshots, tokens, sagas and DLQ; required by `ddl-auto: validate`; proposed under `agent/workspace/.../proposed/`. |
| PROPOSE | `src/main/resources/db/migration/views/V2__audit_history.sql` | Flyway migration for owner-directed `audit_history` table and indexes; proposed under `agent/workspace/.../proposed/`. |
| MODIFY | `agent/jobs/lists/0001-setup.md` | Record 0118 status and later rollout bookkeeping. |
| ADD | `agent/jobs/implementation/0118-axon-framework.md` | Implementation summary including the audit-history exception, caching and Log4j approach. |
| ADD | `agent/jobs/tests/0118-axon-framework.md` | Test report for the job. |

## Rollout to the other services
After `madbyf-synapse` tests pass:
1. Apply the same module/package tree and implementation to each of `madbyf-auth`, `madbyf-estate`,
   `madbyf-finance`, `madbyf-health`, `madbyf-inventory`, `madbyf-marketing`, `madbyf-search`, `madbyf-sis`,
   `madbyf-storage` and `madbyf-synapse` with that service's base package (`com.madbyf.<service>`).
2. Preserve each service's existing protected security configuration. For `madbyf-auth`, use the generic
   Spring Security `Authentication` path of the metadata builder and keep its `authserver` profile group; for
   resource servers keep the `MadbyfPrincipal` fields.
3. Write each service's own `agent/workspace/0118-axon-framework/proposed/` files, implementation summary, test
   report and list update, and open one branch/PR per service as required by the repository git workflow.
4. Do not edit `madbyf-ai`; record the audit history exception in the service decision/implementation summary.

## Tests (one per acceptance check)
- [ ] Given `shared`, `axon` and `config` modules created with `scripts/module.sh`, when Modulith verifies the
      application, then there are no module cycles or illegal dependencies.
- [ ] Given an authenticated resource-server request with a `MadbyfPrincipal`, when the audit context builder runs,
      then `metaVersion`, `service`, `appVersion`, `channel`, `actorType`, `actorId`, `userId`, `accountId`,
      `tenantId`, `requestId`, `requestTime`, `traceId`, `ip` and optional request headers are stamped from trusted
      server/security values.
- [ ] Given an unauthenticated request, when the audit context builder runs, then `actorType=ANONYMOUS`,
      `actorId=anonymous` and the server-observed IP are stamped.
- [ ] Given a client tries to supply `actorId`, `userId`, `accountId`, `tenantId` or `ip` via headers/body, when
      the builder runs, then the server values win and client overrides are ignored.
- [ ] Given a command is dispatched without an audit context or explicit system actor, when the dispatch
      interceptor runs, then it fails with `AUDIT_CONTEXT_MISSING` and no command is handled.
- [ ] Given a command dispatch has a valid audit context, when a command is handled and emits an event, then the
      event carries every required audit key and Axon's `correlationId` is distinct from `requestId`.
- [ ] Given a command is rejected or a handler fails, when the handler interceptor runs, then one structured
      `audit.command` warn line contains command type, outcome, rejection code, actor, `requestId` and `traceId`,
      and no IP.
- [ ] Given a query is dispatched, when the query interceptor runs, then correlation/actor keys are stamped.
- [ ] Given a saga command is sent through `SagaCommandSender`, when it is dispatched, then `actorType=SAGA`,
      `channel=SAGA`, `source` is the saga name, `initiatorId` is copied from the triggering event and the request id
      is deterministic; transient failures are retried a bounded number of times and rejections are not retried.
- [ ] Given a projection handles an event, when JPA auditing stamps an `AuditedEntity`, then `createdAt/By` and
      `lastModifiedAt/By` come from event metadata/timestamp, `deletedAt/By` is set by soft delete and `version`
      increments.
- [ ] Given an audit history event is applied twice (or replayed), when `AuditHistoryProjection` handles it, then
      there is one `audit_history` row keyed by event id and no duplicate.
- [ ] Given the audit history query is called twice with no intervening change, when caching is enabled, then the
      second call uses the cache manager; when the projection updates history, then the cache is evicted.
- [ ] Given a critical aggregate/command handler failure occurs, when the error logging interceptor runs, then a
      Log4j error entry is written and the original exception is rethrown.
- [ ] Given an audit endpoint request, when called with `SCOPE_audit.read`, then it returns one aggregate's events
      through `EventStore`/`QueryGateway`, paged and capped, with metadata and no payload; without the scope it is
      forbidden; the endpoint carries `@Policy("audit:read")` with the temporary scope guard TODO.
- [ ] Given a replay endpoint request, when called with `SCOPE_axon.replay`, then it lists streaming processors and
      status and resets tokens only for processors whose handlers are replay-safe; non-replayable/unavailable
      processors are rejected; without the scope it is forbidden; the endpoint carries
      `@Policy("axon:replay")` with the temporary scope guard TODO.
- [ ] Given a projection class, when it is inspected by the replay registry/tests, then it is marked with Axon
      `@AllowReplay` or `@DisallowReplay`; test projections cover both cases.
- [ ] Given the Flyway migration proposals are reviewed, when `ddl-auto: validate` is exercised against a schema
      built from them, then all Axon JPA entities and `AuditHistoryEntity` validate (or the proposal is recorded as
      validated by review if no Postgres is available in the job environment).
- [ ] Given the boot application context under the test profile, when Axon autoconfiguration runs, then the selected
      serializer loads and the context starts without Vault; adjust `application-axon.yaml` proposal to `jackson3`
      if Jackson 2 is unavailable.

## Out of scope
- Feature aggregates, commands, events, queries, presentations, sagas and projections beyond the audit history
  projection and synthetic test projections.
- Kafka module and activity module creation (jobs 0111, 0112).
- Full schema split into `events`, `views`, `post-processed` and `ops` (job 0104); this job uses the existing
  `views` schema unless answered otherwise.
- Policy evaluation engine implementation; only annotations and temporary scope guards are added.
- Redis/Caffeine cache dependencies, Axon Server, Kafka/AMQP/Mongo Axon extensions, multitenancy and OpenTelemetry.
- Editing `madbyf-ai` or any protected file directly; all protected changes are proposals.
- Running real Postgres/Vault/Kafka system tests.

## Open questions
1. **Audit history exception:** Confirm the owner-directed exception to the central "no audit index table" rule:
   add `AuditHistoryEntity`, `audit_history` table and replayable `AuditHistoryProjection` (no event-sourced
   `AuditAggregate`). Recommended: yes.
2. **Schema placement:** Should Axon tables and `audit_history` live in the existing `views` schema for this job
   (keeping `application-jpa.yaml`/`application-flyway.yaml` simplified until job 0104), or should this job create
   dedicated `events`/`ops` schemas now? Recommended: use `views` now and revisit in 0104.
3. **Log4j dependency choice:** Since `log4j-api` is already compile-transitive through Spring Boot's
   `log4j-to-slf4j` bridge, confirm using `org.apache.logging.log4j` API for aggregate error logging (no POM change)
   rather than SLF4J directly. Recommended: use Log4j API as requested.
4. **Cache implementation:** Confirm an in-memory `ConcurrentMapCacheManager` with `@EnableCaching` (no Redis or
   Caffeine dependency) is acceptable for Spring caching. Recommended: yes for this job; swap later when Redis is
   introduced.
5. **Cross-service approval:** Does approval of this plan cover application of the same implementation pattern to
   the other 10 services after `madbyf-synapse` tests pass, with per-service protected-file proposals and branch/PR,
   or must each service receive its own plan approval first? Recommended: approve rollout pattern now, with
   per-service proposals still applied by the owner.
