package io.jlocalizer.api.config;

import io.jlocalizer.api.L;
import io.jlocalizer.api.LocalizationContext;
import io.jlocalizer.api.provider.DefaultLocalizationProvider;
import io.jlocalizer.api.provider.DefaultParameterFormatter;
import io.jlocalizer.api.spi.LocalizationProvider;
import io.jlocalizer.api.spi.MessageStorage;
import io.jlocalizer.api.spi.ParameterFormatter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.ServiceLoader;

public class JLocalizerConfig {

    private final List<MessageStorage> storages = new ArrayList<>();
    private ParameterFormatter formatter;
    private List<LocalizationContext> fallbackChain = new ArrayList<>();

    public JLocalizerConfig addStorage(MessageStorage storage) {
        this.storages.add(storage);
        return this;
    }

    public JLocalizerConfig formatter(ParameterFormatter formatter) {
        this.formatter = formatter;
        return this;
    }

    public JLocalizerConfig fallback(LocalizationContext fallbackContext) {
        this.fallbackChain = Collections.singletonList(fallbackContext);
        return this;
    }

    public JLocalizerConfig fallbackChain(LocalizationContext... fallbackChain) {
        this.fallbackChain = Arrays.asList(fallbackChain);
        return this;
    }

    public JLocalizerConfig fallbackChain(List<LocalizationContext> fallbackChain) {
        this.fallbackChain = new ArrayList<>(fallbackChain);
        return this;
    }

    public LocalizationProvider build() {
        // Load services from ServiceLoader if not provided explicitly
        if (storages.isEmpty()) {
            ServiceLoader.load(MessageStorage.class).forEach(storages::add);
        }
        if (formatter == null) {
            formatter = ServiceLoader.load(ParameterFormatter.class).findFirst()
                .orElse(new DefaultParameterFormatter());
        }

        return new DefaultLocalizationProvider(storages, formatter, fallbackChain);
    }
    
    public void installGlobal() {
        LocalizationProvider provider = build();
        L.setGlobalProvider(provider);
    }
} 