-- Owner-directed audit history read model derived from Axon event metadata.
-- This table is an explicit exception to the central standard's "no audit index table" rule.

CREATE TABLE IF NOT EXISTS views.audit_history (
    id                 uuid         NOT NULL,
    event_identifier   varchar(255) NOT NULL UNIQUE,
    aggregate_identifier varchar(255),
    sequence_number    bigint,
    event_type         varchar(512),
    event_timestamp    timestamp with time zone NOT NULL,
    meta_version       integer,
    service            varchar(128),
    app_version        varchar(128),
    channel            varchar(32),
    actor_type         varchar(32),
    actor_id           varchar(256),
    user_id            varchar(256),
    tenant_id          varchar(256),
    account_id         varchar(256),
    source             varchar(256),
    initiator_id       varchar(256),
    request_id         varchar(128),
    request_time       timestamp with time zone,
    trace_id           varchar(128),
    ip                 varchar(64),
    user_agent         varchar(256),
    client_id          varchar(256),
    session_id         varchar(128),
    device_id          varchar(256),
    scope_type         varchar(64),
    scope_id           varchar(256),
    policy_id          varchar(256),
    policy_decision_id varchar(256),
    created_by         varchar(255) NOT NULL,
    created_at         timestamp with time zone NOT NULL,
    last_modified_by   varchar(255) NOT NULL,
    last_modified_at   timestamp with time zone NOT NULL,
    deleted_by         varchar(255),
    deleted_at         timestamp with time zone,
    version            bigint       NOT NULL,
    CONSTRAINT pk_audit_history PRIMARY KEY (id)
);
CREATE INDEX IF NOT EXISTS idx_audit_history_aggregate_sequence
    ON views.audit_history (aggregate_identifier, sequence_number);
CREATE INDEX IF NOT EXISTS idx_audit_history_trace_id ON views.audit_history (trace_id);
CREATE INDEX IF NOT EXISTS idx_audit_history_actor_id ON views.audit_history (actor_id);
CREATE INDEX IF NOT EXISTS idx_audit_history_request_id ON views.audit_history (request_id);
