package com.madbyf.synapse.axon.metadata;

import com.madbyf.synapse.shared.audit.AuditContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/** Builds the audit context for every HTTP endpoint request and clears it afterwards. */
public class AuditContextFilter extends OncePerRequestFilter {

    public static final String REQUEST_ATTRIBUTE = AuditContext.class.getName();

    private final AuditContextBuilder contextBuilder;

    public AuditContextFilter(AuditContextBuilder contextBuilder) {
        this.contextBuilder = contextBuilder;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        AuditContext context;
        try {
            context = contextBuilder.build(
                    request, SecurityContextHolder.getContext().getAuthentication());
        } catch (RuntimeException ex) {
            throw ex;
        }
        request.setAttribute(REQUEST_ATTRIBUTE, context);
        AuditContextHolder.set(context);
        try {
            filterChain.doFilter(request, response);
        } finally {
            AuditContextHolder.clear();
        }
    }
}
