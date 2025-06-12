package io.jlocalizer.api.spi;

import io.jlocalizer.api.LocalizationContext;

import java.util.Map;

/**
 * Low-level contract for accessing a specific source of translations.
 */
public interface MessageStorage {

    /**
     * Loads a bundle for a specific context.
     *
     * @param ctx the localization context
     * @return an immutable map of key-to-string translations
     */
    Map<String, String> loadBundle(LocalizationContext ctx);

} 