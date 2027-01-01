-- Axon 4.13 JPA event store, snapshot, token, saga and dead-letter tables in the views schema.
-- Hibernate validates these mappings because spring.jpa.hibernate.ddl-auto is validate.

CREATE SEQUENCE IF NOT EXISTS views.hibernate_sequence;
CREATE SEQUENCE IF NOT EXISTS views.domain_event_entry_seq;
CREATE SEQUENCE IF NOT EXISTS views.association_value_entry_seq;

CREATE TABLE IF NOT EXISTS views.domain_event_entry (
    global_index          bigint       NOT NULL,
    aggregate_identifier  varchar(255) NOT NULL,
    sequence_number       bigint       NOT NULL,
    type                  varchar(255),
    event_identifier      varchar(255) NOT NULL UNIQUE,
    metadata              bytea,
    payload               bytea        NOT NULL,
    payload_type          varchar(255) NOT NULL,
    payload_revision      varchar(255),
    time_stamp            varchar(255) NOT NULL,
    CONSTRAINT pk_domain_event_entry PRIMARY KEY (global_index),
    CONSTRAINT uk_domain_event_entry_aggregate_sequence UNIQUE (aggregate_identifier, sequence_number)
);

CREATE TABLE IF NOT EXISTS views.snapshot_event_entry (
    aggregate_identifier  varchar(255) NOT NULL,
    sequence_number       bigint       NOT NULL,
    type                  varchar(255) NOT NULL,
    event_identifier      varchar(255) NOT NULL UNIQUE,
    metadata              bytea,
    payload               bytea        NOT NULL,
    payload_type          varchar(255) NOT NULL,
    payload_revision      varchar(255),
    time_stamp            varchar(255) NOT NULL,
    CONSTRAINT pk_snapshot_event_entry PRIMARY KEY (aggregate_identifier, sequence_number, type)
);

CREATE TABLE IF NOT EXISTS views.token_entry (
    processor_name  varchar(255) NOT NULL,
    segment         integer      NOT NULL,
    token           bytea,
    token_type      varchar(255),
    timestamp       varchar(255) NOT NULL,
    owner           varchar(255),
    CONSTRAINT pk_token_entry PRIMARY KEY (processor_name, segment)
);

CREATE TABLE IF NOT EXISTS views.saga_entry (
    saga_id          varchar(255) NOT NULL,
    saga_type        varchar(255),
    revision         varchar(255),
    serialized_saga  bytea,
    CONSTRAINT pk_saga_entry PRIMARY KEY (saga_id)
);

CREATE TABLE IF NOT EXISTS views.association_value_entry (
    id                bigint       NOT NULL,
    saga_id           varchar(255) NOT NULL,
    association_key   varchar(255) NOT NULL,
    association_value varchar(255),
    saga_type         varchar(255),
    CONSTRAINT pk_association_value_entry PRIMARY KEY (id)
);
CREATE INDEX IF NOT EXISTS idx_association_value_entry_saga_type_key_value
    ON views.association_value_entry (saga_type, association_key, association_value);
CREATE INDEX IF NOT EXISTS idx_association_value_entry_saga_id_type
    ON views.association_value_entry (saga_id, saga_type);

CREATE TABLE IF NOT EXISTS views.dead_letter_entry (
    dead_letter_id       varchar(255) NOT NULL,
    processing_group     varchar(255) NOT NULL,
    sequence_identifier  varchar(255) NOT NULL,
    sequence_index       bigint       NOT NULL,
    enqueued_at          timestamp with time zone NOT NULL,
    last_touched         timestamp with time zone,
    processing_started   timestamp with time zone,
    cause_type           varchar(255),
    cause_message        varchar(1023),
    diagnostics          bytea,
    message_type         varchar(255) NOT NULL,
    event_identifier     varchar(255) NOT NULL,
    time_stamp           varchar(255) NOT NULL,
    payload_type         varchar(255) NOT NULL,
    payload_revision     varchar(255),
    payload              bytea        NOT NULL,
    metadata             bytea,
    type                 varchar(255),
    aggregate_identifier varchar(255),
    sequence_number      bigint,
    token_type           varchar(255),
    token                bytea,
    CONSTRAINT pk_dead_letter_entry PRIMARY KEY (dead_letter_id),
    CONSTRAINT uk_dead_letter_entry_processing_group_sequence UNIQUE
        (processing_group, sequence_identifier, sequence_index)
);
CREATE INDEX IF NOT EXISTS idx_dead_letter_entry_processing_group
    ON views.dead_letter_entry (processing_group);
CREATE INDEX IF NOT EXISTS idx_dead_letter_entry_processing_group_sequence_identifier
    ON views.dead_letter_entry (processing_group, sequence_identifier);
