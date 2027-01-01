# 0001 Setup and config jobs: synapse

Statuses: todo, analyzed, planned, approved, implemented, verified

- [x] 0001 project skeleton (implemented), brief: `templates/job-library/backend/0001-project-skeleton.md`
- [x] 0002 application yaml per concern (implemented), brief: `templates/job-library/backend/0002-application-yaml.md`
- [x] 0003 docker compose (implemented), brief: `templates/job-library/backend/0003-docker-compose.md`
- [ ] 0004 modules and Modulith tests (todo — module creation split into 0108-0112 below), brief: `templates/job-library/backend/0004-modules.md`
- [ ] 0005 convention tests and endpoint lock (todo), brief: `templates/job-library/backend/0005-convention-tests.md`
- [x] 0101 config: security (implemented), brief: `templates/job-library/backend/0101-security-config.md`
- [ ] 0102 config: server (todo), brief: `templates/job-library/backend/0102-server-config.md`
- [ ] 0103 config: axon (todo — dependencies and minimal yaml done; remaining wiring split into 0113), brief: `templates/job-library/backend/0103-axon-config.md`
- [ ] 0104 data and Flyway (todo), brief: `templates/job-library/backend/0104-data-config.md`
- [ ] 0105 config: kafka (todo), brief: `templates/job-library/backend/0105-kafka-config.md`
- [ ] 0106 config: vault secrets (todo), brief: `templates/job-library/backend/0106-vault-secrets.md`
- [ ] 0107 config: input text filtering (todo), brief: `templates/job-library/backend/0107-input-filtering.md`

## Split jobs: per-module and per-saga concerns

These jobs split the broad 0004 and 0103 scopes so each module/saga concern is implemented and verified separately.

- [ ] 0108 modules: shared (todo) — create the `shared` module with `scripts/module.sh`; add shared audit keys/context types, `AuditedEntity` and shared validation pieces.
- [ ] 0109 modules: config (todo) — create the `config` module; keep security configuration and host `config/axon`, `config/jpa` wiring.
- [ ] 0110 modules: axon (todo) — create the open `axon` module depending on `shared`; add metadata, audit, replay and endpoint packages.
- [ ] 0111 modules: kafka (todo) — create the `kafka` module with `shared` and `axon` dependencies.
- [ ] 0112 modules: activity (todo) — create the normal `activity` module with shared events and projections.
- [ ] 0113 config: axon wiring (todo) — complete `application-axon.yaml` (Postgres/JPA event store, serializer, processor settings, saga store, replay control) and add `config/axon` Java wiring.
- [ ] 0114 axon: audit metadata (todo) — implement audit context builder, dispatch/handler/query interceptors, correlation providers, fail-closed dispatch and JPA auditing auditor/date provider.
- [ ] 0115 axon: audit reader and endpoints (todo) — event-store audit reader through Axon APIs and read-only `@Policy("audit:read")` endpoints.
- [ ] 0116 axon: replay control (todo) — replay endpoints/groups and `@AllowReplay` / `@DisallowReplay` on every projection.
- [ ] 0117 saga: command sender and actor metadata (todo) — `SagaCommandSender`, deterministic saga request ids, bounded transient retries and `SAGA` actor/initiator metadata.
- [x] 0118 axon framework and audit history (implemented) — consolidated owner-directed Axon rollout (modules, metadata, audit history, replay, caching, error logging); protected YAML/migration proposals await owner application.
- [ ] 0119 centralized PBAC enforcement adapter (planned) — thin Spring Method Security PEP calling centralized auth gRPC decision interface; plan at `agent/jobs/plans/0119-pbac-enforcement.md`; awaits owner approval.
