package io.jlocalizer.api.spi;

import io.jlocalizer.api.LocalizationContext;

import java.util.Map;

/**
 * The central interface responsible for finding, loading, and caching message templates.
 */
public interface LocalizationProvider {

    /**
     * Returns the raw, unmodified message template.
     *
     * @param key the message key
     * @param ctx the localization context
     * @return the message template
     */
    String getTemplate(String key, LocalizationContext ctx);

    /**
     * Renders the final message with all parameters substituted.
     *
     * @param key    the message key
     * @param params the named parameters
     * @param ctx    the localization context
     * @return the fully rendered message
     */
    String render(String key, Map<String, Object> params, LocalizationContext ctx);
} 