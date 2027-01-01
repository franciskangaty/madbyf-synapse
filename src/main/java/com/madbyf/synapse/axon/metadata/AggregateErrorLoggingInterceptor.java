package com.madbyf.synapse.axon.metadata;

import com.madbyf.synapse.shared.audit.AuditKeys;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.axonframework.commandhandling.CommandMessage;
import org.axonframework.messaging.InterceptorChain;
import org.axonframework.messaging.MessageHandlerInterceptor;
import org.axonframework.messaging.unitofwork.UnitOfWork;

/**
 * Writes a Log4j error entry for critical aggregate/command failures and always rethrows the original exception where
 * possible.
 */
public class AggregateErrorLoggingInterceptor implements MessageHandlerInterceptor<CommandMessage<?>> {

    private static final Logger CRITICAL_LOG = LogManager.getLogger("audit.aggregate.critical");

    @Override
    public Object handle(UnitOfWork<? extends CommandMessage<?>> unitOfWork, InterceptorChain chain)
            throws Exception {
        CommandMessage<?> message = unitOfWork.getMessage();
        try {
            return chain.proceed();
        } catch (Exception | Error ex) {
            var metadata = message.getMetaData();
            CRITICAL_LOG.error(
                    "Critical aggregate error commandType={} commandId={} actorType={} actorId={} "
                            + "requestId={} traceId={} errorType={}",
                    message.getCommandName(),
                    message.getIdentifier(),
                    metadata.get(AuditKeys.ACTOR_TYPE),
                    metadata.get(AuditKeys.ACTOR_ID),
                    metadata.get(AuditKeys.REQUEST_ID),
                    metadata.get(AuditKeys.TRACE_ID),
                    ex.getClass().getName(),
                    ex);
            throw ex;
        }
    }
}
