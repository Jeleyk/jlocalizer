package io.jlocalizer.api;

import io.jlocalizer.api.spi.LocalizationProvider;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public final class LocalizedMessageBuilder {

    private final String key;
    private final LocalizationProvider provider;
    private final Map<String, Object> params;
    private LocalizationContext context;
    private boolean sealed = false;
    private String cachedResult;

    LocalizedMessageBuilder(String key, LocalizationProvider provider) {
        this.key = Objects.requireNonNull(key);
        this.provider = Objects.requireNonNull(provider);
        this.params = new HashMap<>();
        this.context = null; // by default, use global context
    }

    public LocalizedMessageBuilder p(String name, Object value) {
        if (sealed) {
            throw new IllegalStateException("Cannot modify parameters after message has been rendered.");
        }
        params.put(Objects.requireNonNull(name), value);
        return this;
    }

    public LocalizedMessageBuilder ctx(LocalizationContext ctx) {
        if (sealed) {
            throw new IllegalStateException("Cannot modify context after message has been rendered.");
        }
        this.context = Objects.requireNonNull(ctx);
        return this;
    }

    @Override
    public String toString() {
        if (sealed) {
            return cachedResult;
        }
        synchronized (this) {
            if (sealed) {
                return cachedResult;
            }
            LocalizationContext ctx = (this.context != null) ? this.context : LocalizationContext.global();
            this.cachedResult = provider.render(key, Collections.unmodifiableMap(params), ctx);
            this.sealed = true;
            this.params.clear(); // release memory
            return this.cachedResult;
        }
    }
} 