package com.madbyf.synapse.axon.audit.history;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

/** Cached read service for audit history. */
@Service
public class AuditHistoryQueryService {

    public static final int DEFAULT_PAGE_SIZE = 50;
    public static final int MAX_PAGE_SIZE = 200;

    private final AuditHistoryRepository repository;

    public AuditHistoryQueryService(AuditHistoryRepository repository) {
        this.repository = repository;
    }

    @Cacheable(cacheNames = "auditHistory", key = "#aggregateIdentifier + ':' + #page + ':' + #size")
    public AuditHistoryPage historyForAggregate(String aggregateIdentifier, int page, int size) {
        if (aggregateIdentifier == null || aggregateIdentifier.isBlank()) {
            throw new IllegalArgumentException("aggregateIdentifier must not be blank");
        }
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size <= 0 ? DEFAULT_PAGE_SIZE : size, 1), MAX_PAGE_SIZE);
        Page<AuditHistoryEntity> result = repository.findByAggregateIdentifierOrderBySequenceNumberAsc(
                aggregateIdentifier, PageRequest.of(safePage, safeSize));
        return new AuditHistoryPage(
                result.getContent().stream().map(AuditHistoryView::from).toList(),
                safePage,
                safeSize,
                result.getTotalElements());
    }
}
