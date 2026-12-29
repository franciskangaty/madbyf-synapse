# madbyf-synapse

TODO(owner): describe this repository.

**Stack:** Spring Boot 4 resource server, Java 25, Axon 4.13, Spring Modulith, Postgres

## Getting started

```bash
# system infrastructure, from the madbyf folder
scripts/infra.sh up

# tests (no Vault or containers needed)
mvn verify
```

With nothing set, the active profiles are `resourceserver,dev`. The image is `synapse`.

## Working with agents

The shared skills and standards are in [madbyf-ai](https://github.com/franciskangaty/madbyf-ai). `AGENTS.md` holds this repository's rules, and `agent/find-central.sh` locates the skills.

Jobs are tracked in `agent/jobs/`, in the order of `agent/jobs/lists/`:

| Step | Who | Folder |
|---|---|---|
| Analyze and plan | agent | `analysis/`, `plans/` |
| Feedback | you | `plan-feedback/` (write `Status: approved`) |
| Implement and test | agent | `implementation/`, `tests/` |
| Feedback | you | `implementation-feedback/` |
| Verify | you only | `verification/` |
