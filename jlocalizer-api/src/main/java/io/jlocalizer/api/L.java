package io.jlocalizer.api;

import io.jlocalizer.api.config.JLocalizerConfig;
import io.jlocalizer.api.spi.LocalizationProvider;

import java.util.concurrent.atomic.AtomicReference;

public final class L {

    private static final AtomicReference<LocalizationProvider> GLOBAL_PROVIDER = new AtomicReference<>();

    static {
        // Initialize with a default provider
        GLOBAL_PROVIDER.set(new JLocalizerConfig().build());
    }

    private L() {
        // utility class
    }

    public static LocalizedMessageBuilder l(String key) {
        return new LocalizedMessageBuilder(key, GLOBAL_PROVIDER.get());
    }
    
    public static void setGlobalProvider(LocalizationProvider provider) {
        GLOBAL_PROVIDER.set(provider);
    }
} 