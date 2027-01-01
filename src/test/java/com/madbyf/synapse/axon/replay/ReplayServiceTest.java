package com.madbyf.synapse.axon.replay;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Map;
import org.axonframework.config.EventProcessingConfiguration;
import org.axonframework.eventhandling.EventProcessor;
import org.axonframework.eventhandling.StreamingEventProcessor;
import org.junit.jupiter.api.Test;

class ReplayServiceTest {

    @Test
    void listsProcessorStatusAndResetsReplayableProcessor() {
        EventProcessingConfiguration configuration = mock(EventProcessingConfiguration.class);
        StreamingEventProcessor processor = mock(StreamingEventProcessor.class);
        when(processor.getName()).thenReturn("audit-history");
        when(processor.supportsReset()).thenReturn(true);
        when(processor.processingStatus()).thenReturn(Map.of());
        when(configuration.eventProcessors()).thenReturn(Map.of("audit-history", processor));
        var service = new ReplayService(configuration);

        var processors = service.processors();
        assertThat(processors).hasSize(1);
        assertThat(processors.getFirst().name()).isEqualTo("audit-history");
        assertThat(processors.getFirst().replayable()).isTrue();
        assertThat(processors.getFirst().caughtUp()).isTrue();

        service.reset("audit-history");
        verify(processor).resetTokens();
    }

    @Test
    void rejectsResetForNonReplayableProcessor() {
        EventProcessingConfiguration configuration = mock(EventProcessingConfiguration.class);
        StreamingEventProcessor processor = mock(StreamingEventProcessor.class);
        when(processor.getName()).thenReturn("non-replayable");
        when(processor.supportsReset()).thenReturn(false);
        when(processor.processingStatus()).thenReturn(Map.of());
        when(configuration.eventProcessors()).thenReturn(Map.of("non-replayable", processor));
        var service = new ReplayService(configuration);

        assertThatThrownBy(() -> service.reset("non-replayable"))
                .isInstanceOf(ReplayUnavailableException.class)
                .hasMessageContaining("do not allow replay");
    }

    @Test
    void rejectsUnknownAndNonStreamingProcessors() {
        EventProcessingConfiguration configuration = mock(EventProcessingConfiguration.class);
        EventProcessor processor = mock(EventProcessor.class);
        when(processor.getName()).thenReturn("simple");
        when(configuration.eventProcessors()).thenReturn(Map.of("simple", processor));
        var service = new ReplayService(configuration);

        assertThatThrownBy(() -> service.status("missing"))
                .isInstanceOf(ReplayUnavailableException.class);
        assertThatThrownBy(() -> service.reset("simple"))
                .isInstanceOf(ReplayUnavailableException.class);
        assertThat(service.processors().getFirst().replayable()).isFalse();
    }
}
