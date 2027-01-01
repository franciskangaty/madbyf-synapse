package com.madbyf.synapse.shared.security;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Policy a caller needs for this endpoint.
 *
 * <p>TODO: policy evaluation is not implemented yet; temporary {@code @PreAuthorize} scope checks may be the only
 * remaining guard in the future when policy evaluation is added. Marked as may change.
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface Policy {
    String value();
}
