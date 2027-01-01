package com.madbyf.synapse.config.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;

/** Returns a JSON 403 response when an authenticated request is not authorized. */
public final class JsonAccessDeniedHandler implements AccessDeniedHandler {

    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException accessDeniedException) throws IOException {
        JsonSecurityResponse.write(
                response,
                HttpServletResponse.SC_FORBIDDEN,
                "Forbidden",
                "Access is denied");
    }
}
