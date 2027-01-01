package com.madbyf.synapse.axon.endpoint;

import com.madbyf.synapse.axon.replay.ReplayProcessorView;
import com.madbyf.synapse.axon.replay.ReplayService;
import com.madbyf.synapse.shared.security.Policy;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Replay control endpoints for replayable event processors. */
@RestController
@RequestMapping("/api/{version}/replay")
public class ReplayController {

    @Autowired(required = false)
    private ReplayService replayService;

    public ReplayController() {}

    public ReplayController(ReplayService replayService) {
        this.replayService = replayService;
    }

    // TODO: temporary scope guard; may change. @Policy may be the only guard remaining once policy evaluation exists.
    @GetMapping(path = "/processors", version = "1.0")
    @Policy("axon:replay")
    @PreAuthorize("hasAuthority('SCOPE_axon.replay')")
    public ResponseEntity<List<ReplayProcessorView>> processors() {
        return ResponseEntity.ok(replayService.processors());
    }

    // TODO: temporary scope guard; may change. @Policy may be the only guard remaining once policy evaluation exists.
    @GetMapping(path = "/processors/{name}", version = "1.0")
    @Policy("axon:replay")
    @PreAuthorize("hasAuthority('SCOPE_axon.replay')")
    public ResponseEntity<ReplayProcessorView> status(@PathVariable String name) {
        return ResponseEntity.ok(replayService.status(name));
    }

    // TODO: temporary scope guard; may change. @Policy may be the only guard remaining once policy evaluation exists.
    @PostMapping(path = "/processors/{name}/reset", version = "1.0")
    @Policy("axon:replay")
    @PreAuthorize("hasAuthority('SCOPE_axon.replay')")
    public ResponseEntity<ReplayProcessorView> reset(@PathVariable String name) {
        return ResponseEntity.ok(replayService.reset(name));
    }
}
