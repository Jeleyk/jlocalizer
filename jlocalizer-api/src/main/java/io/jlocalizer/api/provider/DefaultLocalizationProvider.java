package io.jlocalizer.api.provider;

import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.LoadingCache;
import io.jlocalizer.api.LocalizationContext;
import io.jlocalizer.api.exceptions.MissingKeyException;
import io.jlocalizer.api.spi.LocalizationProvider;
import io.jlocalizer.api.spi.MessageStorage;
import io.jlocalizer.api.spi.ParameterFormatter;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

public class DefaultLocalizationProvider implements LocalizationProvider {

    private final List<MessageStorage> storages;
    private final ParameterFormatter formatter;
    private final List<LocalizationContext> fallbackChain;
    private final LoadingCache<LocalizationContext, Map<String, String>> bundleCache;

    public DefaultLocalizationProvider(List<MessageStorage> storages,
                                       ParameterFormatter formatter,
                                       List<LocalizationContext> fallbackChain) {
        this.storages = storages;
        this.formatter = formatter;
        this.fallbackChain = fallbackChain != null ? fallbackChain : Collections.emptyList();

        this.bundleCache = Caffeine.newBuilder()
            .maximumSize(100)
            .expireAfterAccess(10, TimeUnit.MINUTES)
            .build(this::loadBundleForContext);
    }

    @Override
    public String getTemplate(String key, LocalizationContext ctx) {
        // Try primary context
        Map<String, String> bundle = getBundle(ctx);
        String template = bundle.get(key);

        if (template != null) {
            return template;
        }

        // Try fallback chain
        for (LocalizationContext fallbackCtx : fallbackChain) {
            if (!Objects.equals(ctx, fallbackCtx)) {
                bundle = getBundle(fallbackCtx);
                template = bundle.get(key);
                if (template != null) {
                    return template;
                }
            }
        }

        throw new MissingKeyException("Key '" + key + "' not found for context " + ctx);
    }

    @Override
    public String render(String key, Map<String, Object> params, LocalizationContext ctx) {
        String template = getTemplate(key, ctx);
        return formatter.format(template, params, ctx);
    }

    private Map<String, String> getBundle(LocalizationContext ctx) {
        return bundleCache.get(ctx);
    }

    private Map<String, String> loadBundleForContext(LocalizationContext ctx) {
        Map<String, String> result = new ConcurrentHashMap<>();
        for (MessageStorage storage : storages) {
            result.putAll(storage.loadBundle(ctx));
        }
        return result;
    }
} 