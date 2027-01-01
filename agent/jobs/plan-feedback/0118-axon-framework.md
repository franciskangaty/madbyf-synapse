# 0118: plan feedback
Status: approved
## Comments
Owner responses recorded from conversation:
1. No event-sourced audit aggregate; add Spring caching. Add audit history entity/tables/projection for audit aggregates and tables.
2. Roll out to all Spring apps including `madbyf-auth`; run unit tests in `madbyf-synapse` first.
3. Mark a TODO that the temporary scope checks may change and that `@Policy` may be the only remaining guard in the future.
4. On aggregate error management, write a Log4j log entry and throw an exception where possible; check critical error entries in aggregates.
5. Implement now.
