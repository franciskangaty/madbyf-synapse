package com.madbyf.synapse.axon.replay;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.axonframework.config.EventProcessingConfiguration;
import org.axonframework.eventhandling.EventProcessor;
import org.axonframework.eventhandling.EventTrackerStatus;
import org.axonframework.eventhandling.StreamingEventProcessor;
import org.springframework.stereotype.Service;

/** Exposes replay status and resets tokens only for streaming processors that support replay. */
@Service
public class ReplayService {

    private final EventProcessingConfiguration processingConfiguration;

    public ReplayService(EventProcessingConfiguration processingConfiguration) {
        this.processingConfiguration = processingConfiguration;
    }

    public List<ReplayProcessorView> processors() {
        return processingConfiguration.eventProcessors().values().stream()
                .map(this::viewOf)
                .sorted(Comparator.comparing(ReplayProcessorView::name))
                .toList();
    }

    public ReplayProcessorView status(String processorName) {
        EventProcessor processor = processingConfiguration.eventProcessors().get(processorName);
        if (processor == null) {
            throw new ReplayUnavailableException("Unknown event processor: " + processorName);
        }
        return viewOf(processor);
    }

    public ReplayProcessorView reset(String processorName) {
        EventProcessor processor = processingConfiguration.eventProcessors().get(processorName);
        if (processor == null) {
            throw new ReplayUnavailableException("Unknown event processor: " + processorName);
        }
        if (!(processor instanceof StreamingEventProcessor streaming)) {
            throw new ReplayUnavailableException("Event processor does not support replay: " + processorName);
        }
        if (!streaming.supportsReset()) {
            throw new ReplayUnavailableException("Event processor handlers do not allow replay: " + processorName);
        }
        streaming.resetTokens();
        return viewOf(streaming);
    }

    private ReplayProcessorView viewOf(EventProcessor processor) {
        String name = processor.getName();
        if (processor instanceof StreamingEventProcessor streaming) {
            Map<Integer, EventTrackerStatus> statuses = streaming.processingStatus();
            boolean replaying = streaming.isReplaying()
                    || statuses.values().stream().anyMatch(EventTrackerStatus::isReplaying);
            boolean caughtUp = statuses.values().stream().allMatch(EventTrackerStatus::isCaughtUp);
            boolean errorState = statuses.values().stream().anyMatch(EventTrackerStatus::isErrorState);
            return new ReplayProcessorView(
                    name, streaming.supportsReset(), replaying, caughtUp, errorState, statuses.size());
        }
        return new ReplayProcessorView(name, false, false, true, false, 0);
    }
}
