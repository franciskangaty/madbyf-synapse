# 0001 project skeleton: implementation

## Done
- Maven project on Spring Boot 4.1.3 and Java 25 with the Maven wrapper.
- Application class `com.madbyf.synapse.SynapseApplication` and a context-load test.
- Base dependencies for web MVC, security, JPA, Flyway, Vault, Kafka, Modulith and testing.

## Differences from the plan
- Implemented together with the application-yaml and Docker Compose concerns in the config PR. No pre-implementation analysis/plan artifacts were recorded for this job; the owner accepted the previous implementation after the tests passed.

## Not done or not tested
- `src/test/resources/application-test.yaml` does not exist yet, so the acceptance check "test profile starts the context without Vault" remains open.
- A full `mvn verify` run is not recorded in this job file; targeted tests passed.
