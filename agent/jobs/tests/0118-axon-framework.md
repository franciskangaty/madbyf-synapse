# 0118: tests

| Acceptance check | Test | Result (pass/fail/not run) |
|---|---|---|
| Modulith modules verify | `AxonModulesTests.modulesVerify` | pass |
| Authenticated principal metadata | `SpringSecurityAuditContextBuilderTest.buildsMetadataFromAuthenticatedPrincipalAndRequest` | pass |
| Client overrides ignored / trusted proxy | `SpringSecurityAuditContextBuilderTest.ignoresForwardedForFromUntrustedProxy` | pass |
| Anonymous metadata | `SpringSecurityAuditContextBuilderTest.buildsAnonymousContextWithoutAuthentication` | pass |
| Command fail-closed | `CommandAuditInterceptorsTest.dispatchFailsClosedWithoutAuditContext` | pass |
| Command metadata stamped | `CommandAuditInterceptorsTest.dispatchStampsAllContextKeysAndOverwritesClientAuditKeys` | pass |
| Explicit saga/system actor | `CommandAuditInterceptorsTest.explicitSystemActorIsAllowedWithoutRequestContext` | pass |
| Query metadata stamped | `CommandAuditInterceptorsTest.queryInterceptorStampsContextKeysForCorrelation` | pass |
| Correlation provider copies keys | `CommandAuditInterceptorsTest.correlationProviderCopiesKnownKeysExceptCorrelationId` | pass |
| Handler re-check/rethrow | `CommandAuditInterceptorsTest.handlerInterceptorRechecksRequiredKeysAndRethrows` | pass |
| Structured warn log path | `CommandAuditInterceptorsTest.handlerInterceptorRethrowsHandlerFailure` | pass (log observed in test output) |
| Critical Log4j error + rethrow | `CommandAuditInterceptorsTest.aggregateErrorLoggingInterceptorRethrowsCriticalFailure` | pass (log observed in test output) |
| Saga metadata/deterministic id | `SagaCommandSenderTest.stampsSagaActorAndDeterministicRequestId` | pass |
| Saga retry bounds / no rejection retry | `SagaCommandSenderTest.retriesTransientFailuresBounded`, `neverRetriesDomainRejection` | pass |
| Audit reader metadata/no payload/cap | `AxonAuditReaderTest` | pass |
| Audit history mapping/idempotence/reset | `AuditHistoryProjectionTest` | pass |
| Caching and eviction | `AuditHistoryCachingTest.cachesHistoryQueryAndEvictsOnProjection` | pass |
| JPA auditor/date provider | `AxonAuditProvidersTest.auditorAndDateTimeProviderReadCurrentAxonMessage` | pass |
| Replay listing/reset/rejection | `ReplayServiceTest` | pass |
| Endpoint policy/scope annotations | `AuditAndReplayEndpointsTest` | pass |
| Existing security behavior | `SecurityConfigTest` | pass |
| Full `mvn verify` / boot context / Postgres validation | not run (Vault/Postgres unavailable, protobuf plugin needs sources) | not run |

## Earlier tests
- Existing security and application tests were kept; `SecurityConfigTest` passes. `AssetApplicationTests` was not
  run because the environment cannot start Vault/Postgres; it remains unchanged.
