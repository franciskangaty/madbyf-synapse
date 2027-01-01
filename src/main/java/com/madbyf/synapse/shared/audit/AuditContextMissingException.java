package com.madbyf.synapse.shared.audit;

/** Thrown when a command is dispatched without an audit context or an explicit system actor. */
public class AuditContextMissingException extends RuntimeException {

    private final String code = AuditKeys.AUDIT_CONTEXT_MISSING_CODE;

    public AuditContextMissingException(String message) {
        super(message);
    }

    public String code() {
        return code;
    }
}
