package com.madbyf.synapse.axon.audit.history;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.madbyf.synapse.config.cache.CacheConfiguration;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.PageImpl;

class AuditHistoryCachingTest {

    private AnnotationConfigApplicationContext context;
    private AuditHistoryRepository repository;

    @Configuration
    static class TestConfig {
        @Bean
        AuditHistoryRepository auditHistoryRepository() {
            return mock(AuditHistoryRepository.class);
        }
    }

    @BeforeEach
    void setUp() {
        context = new AnnotationConfigApplicationContext();
        context.register(CacheConfiguration.class, TestConfig.class, AuditHistoryQueryService.class, AuditHistoryProjection.class);
        context.refresh();
        repository = context.getBean(AuditHistoryRepository.class);
        when(repository.findByAggregateIdentifierOrderBySequenceNumberAsc(eq("asset-1"), any()))
                .thenReturn(new PageImpl<>(List.of()));
    }

    @AfterEach
    void tearDown() {
        context.close();
    }

    @Test
    void cachesHistoryQueryAndEvictsOnProjection() {
        AuditHistoryQueryService service = context.getBean(AuditHistoryQueryService.class);
        AuditHistoryProjection projection = context.getBean(AuditHistoryProjection.class);

        AuditHistoryPage first = service.historyForAggregate("asset-1", 0, 50);
        AuditHistoryPage second = service.historyForAggregate("asset-1", 0, 50);

        assertThat(first.entries()).isEmpty();
        assertThat(second.entries()).isEmpty();
        verify(repository, times(1)).findByAggregateIdentifierOrderBySequenceNumberAsc(eq("asset-1"), any());

        var event = new org.axonframework.eventhandling.GenericEventMessage<>(
                "event-1", "payload", java.util.Map.of(), java.time.Instant.parse("2027-01-01T12:00:00Z"));
        projection.on(event);
        service.historyForAggregate("asset-1", 0, 50);

        verify(repository, times(2)).findByAggregateIdentifierOrderBySequenceNumberAsc(eq("asset-1"), any());
    }
}
