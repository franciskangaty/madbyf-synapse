package com.madbyf.synapse.axon.metadata;

import com.madbyf.synapse.shared.audit.AuditContextMissingException;
import com.madbyf.synapse.shared.audit.AuditKeys;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.axonframework.commandhandling.CommandMessage;
import org.axonframework.messaging.InterceptorChain;
import org.axonframework.messaging.MessageHandlerInterceptor;
import org.axonframework.messaging.unitofwork.UnitOfWork;

/** Re-checks audit metadata at command handling and logs one structured warning for rejections/failures. */
public class CommandAuditHandlerInterceptor implements MessageHandlerInterceptor<CommandMessage<?>> {

    private static final Logger AUDIT_LOG = LogManager.getLogger("audit.command");

    @Override
    public Object handle(UnitOfWork<? extends CommandMessage<?>> unitOfWork, InterceptorChain chain)
            throws Exception {
        CommandMessage<?> message = unitOfWork.getMessage();
        try {
            AuditMetadataSanitizer.requireRequiredKeys(message.getMetaData());
        } catch (AuditContextMissingException ex) {
            logFailure(message, "REJECTED", ex);
            throw ex;
        }
        try {
            return chain.proceed();
        } catch (Exception | Error ex) {
            logFailure(message, "FAILED", ex);
            throw ex;
        }
    }

    private void logFailure(CommandMessage<?> message, String outcome, Throwable error) {
        var metadata = message.getMetaData();
        AUDIT_LOG.warn(
                "audit.command commandType={} outcome={} rejectionCode={} actorType={} actorId={} "
                        + "requestId={} traceId={}",
                message.getCommandName(),
                outcome,
                rejectionCode(error),
                metadata.get(AuditKeys.ACTOR_TYPE),
                metadata.get(AuditKeys.ACTOR_ID),
                metadata.get(AuditKeys.REQUEST_ID),
                metadata.get(AuditKeys.TRACE_ID));
    }

    private static String rejectionCode(Throwable error) {
        if (error instanceof AuditContextMissingException missing) {
            return missing.code();
        }
        Throwable current = error;
        while (current != null) {
            if (current instanceof AuditContextMissingException missing) {
                return missing.code();
            }
            try {
                var method = current.getClass().getMethod("code");
                Object value = method.invoke(current);
                if (value != null) {
                    return value.toString();
                }
            } catch (ReflectiveOperationException ignored) {
                // continue with simple class name
            }
            current = current.getCause() == current ? null : current.getCause();
        }
        return error.getClass().getSimpleName();
    }
}
