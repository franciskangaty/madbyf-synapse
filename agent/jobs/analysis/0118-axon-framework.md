# 0118 Axon framework and audit history: analysis

## Scope of this analysis
This is the read-only analysis for an owner-directed, consolidated Axon rollout in `madbyf-synapse`, followed by
replication to the other ten Spring services (`auth`, `estate`, `finance`, `health`, `inventory`, `marketing`,
`search`, `sis`, `storage`, `synapse`). It consolidates the implementation work currently listed as split jobs
0108-0110 and 0113-0117, and adds the owner's requested audit history, Spring caching and aggregate error logging.

## Current state
- All 11 services are Spring Boot 4.1.3 / Java 25 services built with Maven and Spring Modulith 2.1.3.
- Each service already has the Axon 4.13.0 BOM, `axon-spring-boot-starter` and `axon-test` in `pom.xml`.
- Each service has a simplified `application-axon.yaml` that only disables Axon Server and selects the Jackson
  serializer for general, event and message messages.
- Security configuration is implemented in all 11 services. Resource services expose a `MadbyfPrincipal` with
  `userId`, optional `accountId` and `tenantId`, and JWT authorities. `madbyf-auth` is an authorization server with
  form login / one-time-token / WebAuthn and does not use the resource-server principal shape.
- JPA and Flyway are configured against the single `views` schema with `ddl-auto: validate`. There are currently no
  Flyway migrations, no feature modules, no aggregates, no events and no projections.
- `config/security` (and in `madbyf-auth`, `config/server`) already exist under the service base package, so a
  `config` Modulith module cannot be created by `module.sh new` without first moving the existing `config` directory
  aside temporarily.
- `scripts/module.sh` supports `shared`, `axon` and `config` module types. `shared` and `axon` are open modules;
  `config` is closed and depends on `shared` and `axon`.
- `spring-context` already provides Spring's cache abstraction and `ConcurrentMapCacheManager`; no cache dependency
  is currently on the classpath.
- `log4j-api` is already on the compile classpath transitively through Spring Boot's `log4j-to-slf4j` bridge; runtime
  Log4j API calls are routed to SLF4J/Logback, so using `org.apache.logging.log4j` requires no POM change.
- Axon 4.13 Spring Boot autoconfiguration provides JPA event storage, token storage, saga storage and a sequenced
  dead-letter queue when JPA is present. Their default JPA entities require Flyway-owned tables because JPA uses
  `ddl-auto: validate`.
- Relevant Axon 4.13 APIs verified from the local jars/sources:
  - `EventStore.readEvents(String aggregateIdentifier, long firstSequenceNumber)`
  - `StreamingEventProcessor.supportsReset()`, `resetTokens(...)`, `processingStatus()`, `isReplaying()`
  - `EventProcessingConfiguration.eventProcessors()`, `eventProcessorByProcessingGroup(...)`, `tokenStore(...)`,
    `sagaStore()`, `deadLetterQueue(...)`
  - `Configurer.configureCorrelationDataProviders(...)`, `MessageDispatchInterceptor`,
    `MessageHandlerInterceptor`, `CorrelationDataProvider`
  - `@AllowReplay`, `@DisallowReplay`, `@ResetHandler`, `ReplayToken.isReplay(...)`
  - Event handler parameter resolvers for `Message`, `Metadata`, `@MetaDataValue`, `@SourceId`, `@SequenceNumber`,
    `@Timestamp`, `@MessageIdentifier`.
- The Axon default JPA entity table names (under Hibernate's default naming strategy) are:
  `domain_event_entry`, `snapshot_event_entry`, `token_entry`, `saga_entry`, `association_value_entry`,
  `dead_letter_entry`, `dead_letter_event_entry` (embedded within the dead-letter row).
- The existing serializer value `jackson` refers to Jackson 2, while Spring Boot 4 defaults to Jackson 3
  (`jackson3` in Axon). The application context must be exercised to confirm the correct serializer setting.

## Risks and constraints
- Flyway migrations are protected (`**/db/migration/**`) and must be proposed, not edited in place.
- `application-axon.yaml` is configuration and will be proposed per the configuration standard even though the
  current service protected-path list only lists `pom.xml`, migrations and security configuration explicitly.
- `config/security` and `config/authorizationserver`-like paths are protected; existing security behavior must be
  preserved and not reworked.
- The audit standard says there is no audit index table. The owner explicitly requested `AuditHistoryEntity`, audit
  history tables and a projection; this is an owner-directed exception and must be recorded in the service decision
  and implementation summary.
- No database-backed tests are available without adding Testcontainers (explicitly forbidden by the testing skill).
  Tests should use Axon fixtures, mock MVC slices and unit tests; migration SQL is validated by review/resources
  and by context validation where possible.
- No feature aggregates or projections exist yet in the services, so the audit history projection must handle any
  domain event generically and the replay control/endpoints need synthetic test processors/projections.
- `madbyf-auth` has a different security model and profile group (`authserver` vs `resourceserver`). The shared
  security metadata builder must read generic `Authentication` details, not assume `MadbyfPrincipal`.

## Proposed direction
- Create `shared`, `axon` and `config` modules with `scripts/module.sh`; use a temporary directory move for the
  existing `config` directory so `module.sh new config` generates the module metadata, then restore existing
  security/server config packages under it.
- Put shared audit keys/context enums, `AuditedEntity`, `Policy` / `PublicEndpoint` and `SagaCommandSender` in
  `shared`.
- Put audit metadata builders/interceptors/correlation providers, JPA auditing providers, audit reader/history,
  replay control and endpoints in `axon`.
- Put `config/axon`, `config/jpa` and `config/cache` wiring in `config`.
- Add a replayable `AuditHistoryProjection` writing `audit_history` rows from every domain event's metadata and
  timestamp, idempotently keyed by event identifier.
- Add `@EnableCaching` with a `ConcurrentMapCacheManager` and use caching on audit history reads with eviction on
  projection updates.
- Add a command-handler interceptor that logs critical aggregate/command failures with Log4j and rethrows the
  original exception.
- Propose Flyway migrations for the Axon JPA tables and `audit_history` in the existing `views` schema, plus the
  updated `application-axon.yaml`.
- Implement and test in `madbyf-synapse` first, then replicate the approved implementation to the other 10 services
  including `madbyf-auth`.
