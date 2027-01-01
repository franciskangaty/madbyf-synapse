package com.madbyf.synapse.axon.audit.history;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/** Repository for the owner-directed audit history read model. */
public interface AuditHistoryRepository extends JpaRepository<AuditHistoryEntity, UUID> {

    boolean existsByEventIdentifier(String eventIdentifier);

    Optional<AuditHistoryEntity> findByEventIdentifier(String eventIdentifier);

    Page<AuditHistoryEntity> findByAggregateIdentifierOrderBySequenceNumberAsc(
            String aggregateIdentifier, Pageable pageable);
}
