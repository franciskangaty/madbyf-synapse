package com.madbyf.synapse.axon.endpoint;

import com.madbyf.synapse.axon.replay.ReplayUnavailableException;
import com.madbyf.synapse.shared.audit.AuditContextMissingException;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Maps audit/replay errors to safe problem responses. */
@RestControllerAdvice(assignableTypes = {AuditController.class, ReplayController.class})
public class AxonExceptionHandler {

    @ExceptionHandler(ReplayUnavailableException.class)
    ResponseEntity<Map<String, Object>> handleReplay(ReplayUnavailableException error) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", error.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<Map<String, Object>> handleBadRequest(IllegalArgumentException error) {
        return ResponseEntity.badRequest().body(Map.of("error", error.getMessage()));
    }

    @ExceptionHandler(AuditContextMissingException.class)
    ResponseEntity<Map<String, Object>> handleAuditContext(AuditContextMissingException error) {
        return ResponseEntity.badRequest().body(Map.of("error", error.code(), "message", error.getMessage()));
    }
}
