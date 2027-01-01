# 0103 config: axon: implementation (partial, split)

## Done
- Added the Axon 4.13.0 BOM and the `axon-spring-boot-starter` / `axon-test` dependencies.
- Narrowed the service profile group to this service's type (`resourceserver`).
- Added the minimal `application-axon.yaml` with Axon Server disabled and Jackson serializers for general messages, events and messages.

## Differences from the plan
- The broad 0103 brief is split into separate per-module/per-saga jobs in `0001-setup.md` (shared/config/axon/kafka/activity modules, Axon wiring, audit metadata, audit endpoints, replay control, saga command handling). This summary covers only the already-completed dependency and base-yaml part.
- No pre-implementation plan artifacts were recorded; the owner accepted the previous implementation after the tests passed.

## Not done or not tested
- Postgres/JPA event store, processor settings, saga store, Axon Java wiring in `config/axon`.
- Audit metadata builder/interceptors, JPA auditing providers, audit reader/endpoints, replay control and projection replay annotations.
- No Axon-specific tests were added yet.
