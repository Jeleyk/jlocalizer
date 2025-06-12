package io.jlocalizer.api.provider;

import io.jlocalizer.api.LocalizationContext;
import io.jlocalizer.api.spi.MessageStorage;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.MissingResourceException;
import java.util.ResourceBundle;

public class ClasspathBundleStorage implements MessageStorage {

    private final String baseName;

    public ClasspathBundleStorage(String baseName) {
        this.baseName = baseName;
    }

    @Override
    public Map<String, String> loadBundle(LocalizationContext ctx) {
        try {
            ResourceBundle bundle = ResourceBundle.getBundle(baseName, ctx.asLocale());
            Map<String, String> map = new HashMap<>();
            for (String key : bundle.keySet()) {
                map.put(key, bundle.getString(key));
            }
            return Collections.unmodifiableMap(map);
        } catch (MissingResourceException e) {
            return Collections.emptyMap();
        }
    }
} 