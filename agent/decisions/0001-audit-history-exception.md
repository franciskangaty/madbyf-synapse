# 0001 Audit history table exception

- Date: 2027-01-01
- Status: accepted (owner-directed in job 0118)

The central audit standard says there is no audit index table. The owner directed that this service keeps an
`audit_history` table with `AuditHistoryEntity` and a replayable projection derived from Axon event metadata, while
still having no event-sourced `AuditAggregate`. This decision records that exception without editing `madbyf-ai`.
