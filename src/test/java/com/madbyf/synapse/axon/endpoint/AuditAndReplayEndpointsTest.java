package com.madbyf.synapse.axon.endpoint;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.madbyf.synapse.axon.audit.AuditEventsQuery;
import com.madbyf.synapse.axon.audit.AuditPage;
import com.madbyf.synapse.axon.audit.history.AuditHistoryPage;
import com.madbyf.synapse.axon.audit.history.AuditHistoryQuery;
import com.madbyf.synapse.axon.replay.ReplayProcessorView;
import com.madbyf.synapse.axon.replay.ReplayService;
import com.madbyf.synapse.shared.security.Policy;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.axonframework.queryhandling.QueryGateway;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

class AuditAndReplayEndpointsTest {

    @Test
    void auditControllerCarriesPolicyAndTemporaryScopeGuards() throws Exception {
        QueryGateway gateway = mock(QueryGateway.class);
        when(gateway.query(eq("audit.events"), any(AuditEventsQuery.class), eq(AuditPage.class)))
                .thenReturn(CompletableFuture.completedFuture(new AuditPage(List.of(), 0, 50, false)));
        when(gateway.query(eq("audit.history"), any(AuditHistoryQuery.class), eq(AuditHistoryPage.class)))
                .thenReturn(CompletableFuture.completedFuture(new AuditHistoryPage(List.of(), 0, 50, 0)));
        var controller = new AuditController(gateway);

        assertThat(controller.aggregateEvents("asset-1", -1, 0, 50).getStatusCode().value()).isEqualTo(200);
        assertThat(controller.aggregateHistory("asset-1", 0, 50).getStatusCode().value()).isEqualTo(200);

        var eventsMethod = AuditController.class.getMethod(
                "aggregateEvents", String.class, long.class, int.class, int.class);
        assertThat(eventsMethod.getAnnotation(Policy.class).value()).isEqualTo("audit:read");
        assertThat(eventsMethod.getAnnotation(PreAuthorize.class).value()).contains("SCOPE_audit.read");
    }

    @Test
    void replayControllerCarriesPolicyAndTemporaryScopeGuards() throws Exception {
        ReplayService service = mock(ReplayService.class);
        when(service.processors()).thenReturn(List.of(new ReplayProcessorView("audit-history", true, false, true, false, 1)));
        when(service.status("audit-history"))
                .thenReturn(new ReplayProcessorView("audit-history", true, false, true, false, 1));
        when(service.reset("audit-history"))
                .thenReturn(new ReplayProcessorView("audit-history", true, true, false, false, 1));
        var controller = new ReplayController(service);

        assertThat(controller.processors().getStatusCode().value()).isEqualTo(200);
        assertThat(controller.status("audit-history").getStatusCode().value()).isEqualTo(200);
        assertThat(controller.reset("audit-history").getStatusCode().value()).isEqualTo(200);

        var processorsMethod = ReplayController.class.getMethod("processors");
        assertThat(processorsMethod.getAnnotation(Policy.class).value()).isEqualTo("axon:replay");
        assertThat(processorsMethod.getAnnotation(PreAuthorize.class).value()).contains("SCOPE_axon.replay");
        var resetMethod = ReplayController.class.getMethod("reset", String.class);
        assertThat(resetMethod.getAnnotation(Policy.class).value()).isEqualTo("axon:replay");
        assertThat(resetMethod.getAnnotation(PreAuthorize.class).value()).contains("SCOPE_axon.replay");
    }
}
