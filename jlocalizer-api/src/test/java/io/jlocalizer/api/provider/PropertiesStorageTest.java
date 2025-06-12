package io.jlocalizer.api.provider;

import io.jlocalizer.api.LocalizationContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class PropertiesStorageTest {

    private PropertiesStorage storage;

    @BeforeEach
    void setUp() {
        // "test" is the base name, corresponding to test_en.properties, test_fr.properties etc.
        storage = new PropertiesStorage("test");
    }

    @Test
    void loadBundle_forExistingContext_shouldLoadProperties() {
        LocalizationContext ctx = new LocalizationContext("en", null);
        Map<String, String> bundle = storage.loadBundle(ctx);
        assertFalse(bundle.isEmpty());
        assertEquals("Hello", bundle.get("greeting"));
        assertEquals("Goodbye", bundle.get("farewell"));
    }

    @Test
    void loadBundle_forAnotherExistingContext_shouldLoadProperties() {
        LocalizationContext ctx = new LocalizationContext("fr", null);
        Map<String, String> bundle = storage.loadBundle(ctx);
        assertFalse(bundle.isEmpty());
        assertEquals("Bonjour", bundle.get("greeting"));
        assertNull(bundle.get("farewell"));
    }

    @Test
    void loadBundle_forNonExistingContext_shouldReturnEmptyMap() {
        LocalizationContext ctx = new LocalizationContext("de", null);
        Map<String, String> bundle = storage.loadBundle(ctx);
        assertTrue(bundle.isEmpty());
    }
} 