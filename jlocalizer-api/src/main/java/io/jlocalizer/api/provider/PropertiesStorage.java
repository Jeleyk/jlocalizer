package io.jlocalizer.api.provider;

import io.jlocalizer.api.LocalizationContext;
import io.jlocalizer.api.spi.MessageStorage;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

public class PropertiesStorage implements MessageStorage {

    private final String baseName;

    public PropertiesStorage(String baseName) {
        this.baseName = baseName;
    }

    @Override
    public Map<String, String> loadBundle(LocalizationContext ctx) {
        String resourceName = toResourceName(ctx);
        try (InputStream stream = Thread.currentThread().getContextClassLoader().getResourceAsStream(resourceName)) {
            if (stream == null) {
                return Collections.emptyMap();
            }
            Properties properties = new Properties();
            properties.load(new InputStreamReader(stream, StandardCharsets.UTF_8));
            Map<String, String> map = new HashMap<>();
            for (String key : properties.stringPropertyNames()) {
                map.put(key, properties.getProperty(key));
            }
            return Collections.unmodifiableMap(map);
        } catch (IOException e) {
            // In a real app, you might want a logger here
            return Collections.emptyMap();
        }
    }

    private String toResourceName(LocalizationContext ctx) {
        String language = ctx.getLanguage();
        String region = ctx.getRegion();
        StringBuilder sb = new StringBuilder(baseName.replace('.', '/'));
        if (language != null && !language.isEmpty()) {
            sb.append('_').append(language);
            if (region != null && !region.isEmpty()) {
                sb.append('_').append(region);
            }
        }
        sb.append(".properties");
        return sb.toString();
    }
} 