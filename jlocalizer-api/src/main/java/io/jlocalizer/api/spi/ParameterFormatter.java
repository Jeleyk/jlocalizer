package io.jlocalizer.api.spi;

import io.jlocalizer.api.LocalizationContext;

import java.util.Map;

/**
 * An interface responsible for combining a template and named values.
 */
public interface ParameterFormatter {

    /**
     * Formats a message template with the given parameters.
     *
     * @param template the message template
     * @param params   the named parameters
     * @param ctx      the localization context for locale-specific formatting
     * @return the formatted string
     */
    String format(String template, Map<String, Object> params, LocalizationContext ctx);
} 