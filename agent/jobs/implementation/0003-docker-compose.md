# 0003 docker compose: implementation

## Done
- One `docker-compose.yml` with `postgres`, dev-only `postgres-dev-port`, prod-only `flyway` and the `synapse` service.
- `postgres` and `flyway` publish no host ports; the service joins the external network `madbyf`.
- Secrets/configuration come from placeholders; no real secrets are in the compose file.
- `scripts/check-compose.sh` passes (`RESULT: OK`) for this repository.

## Differences from the plan
- Implemented together with the skeleton and application-yaml concerns in the config PR. No pre-implementation plan artifacts were recorded; the owner accepted the previous implementation after the tests passed.

## Not done or not tested
- Containers were not started as part of this job; only the central compose validation script was run.
