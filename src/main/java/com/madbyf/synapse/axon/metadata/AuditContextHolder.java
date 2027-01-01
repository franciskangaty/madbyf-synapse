package com.madbyf.synapse.axon.metadata;

import com.madbyf.synapse.shared.audit.AuditContext;

/** Holds the audit context for the current request/dispatch thread. */
public final class AuditContextHolder {

    private static final ThreadLocal<AuditContext> CURRENT = new ThreadLocal<>();

    private AuditContextHolder() {}

    public static void set(AuditContext context) {
        if (context == null) {
            CURRENT.remove();
        } else {
            CURRENT.set(context);
        }
    }

    public static AuditContext get() {
        return CURRENT.get();
    }

    public static AuditContext require() {
        AuditContext context = CURRENT.get();
        if (context == null) {
            throw new com.madbyf.synapse.shared.audit.AuditContextMissingException(
                    com.madbyf.synapse.shared.audit.AuditKeys.AUDIT_CONTEXT_MISSING_CODE
                            + ": no audit context is active for this dispatch");
        }
        return context;
    }

    public static void clear() {
        CURRENT.remove();
    }
}
