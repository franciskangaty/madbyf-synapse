# 0002 application yaml per concern: implementation

## Done
- Base `application.yaml` with service name, default `<profile>,dev`, profile group and API versioning.
- Split the configuration into one file per concern: `application-<concern>.yaml`, plus `application-dev.yaml` and `application-prod.yaml` overrides.
- `application-vault.yaml` imports Vault and contains no real secrets; security concern files were completed later in job 0101.
- The service profile group was narrowed to the service type when Axon was added.

## Differences from the plan
- Some configurations are intentionally simplified in the concern files: `application-axon.yaml` only disables Axon Server and selects the Jackson serializer; `application-kafka.yaml` contains the base bootstrap/consumer keys and leaves the rest as comments for later; `application-vault.yaml` uses local/minimal settings; `application-web.yaml`, `application-actuator.yaml` and the security files contain minimal service defaults.
- Implemented together with the skeleton and Docker Compose concerns in one config PR. No pre-implementation plan artifacts were recorded; the owner accepted the previous implementation after the tests passed.

## Not done or not tested
- `ApplicationYamlFilesTests` has not been copied yet (job 0005), so the convention-test acceptance item is open.
- No `src/test/resources/application-test.yaml` exists yet.
