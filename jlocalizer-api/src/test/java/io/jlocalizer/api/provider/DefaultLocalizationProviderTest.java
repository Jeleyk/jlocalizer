package io.jlocalizer.api.provider;

import io.jlocalizer.api.LocalizationContext;
import io.jlocalizer.api.exceptions.MissingKeyException;
import io.jlocalizer.api.spi.MessageStorage;
import io.jlocalizer.api.spi.ParameterFormatter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.Collections;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DefaultLocalizationProviderTest {

    @Mock
    private MessageStorage storage1;
    @Mock
    private ParameterFormatter formatter;

    private DefaultLocalizationProvider provider;
    private LocalizationContext enCtx;
    private LocalizationContext frCtx;
    private LocalizationContext deCtx;

    @BeforeEach
    void setUp() {
        enCtx = new LocalizationContext("en", "US");
        frCtx = new LocalizationContext("fr", "FR");
        deCtx = new LocalizationContext("de", "DE");
    }

    @Test
    void getTemplate_shouldReturnTemplateFromStorage() {
        provider = new DefaultLocalizationProvider(Collections.singletonList(storage1), formatter, null);
        when(storage1.loadBundle(enCtx)).thenReturn(Collections.singletonMap("key1", "value1"));

        String template = provider.getTemplate("key1", enCtx);
        assertEquals("value1", template);
    }

    @Test
    void getTemplate_withFallbackChain_shouldIterateAndUseFallback() {
        // Fallback chain: DE -> FR -> EN
        provider = new DefaultLocalizationProvider(
            Collections.singletonList(storage1),
            formatter,
            Arrays.asList(frCtx, enCtx)
        );

        // Mock behavior: DE and FR bundles are empty for "key1", EN has it.
        when(storage1.loadBundle(deCtx)).thenReturn(Collections.emptyMap());
        when(storage1.loadBundle(frCtx)).thenReturn(Collections.emptyMap());
        when(storage1.loadBundle(enCtx)).thenReturn(Collections.singletonMap("key1", "fallback_en_value"));

        // Action: Request a key that only exists in the last fallback context
        String template = provider.getTemplate("key1", deCtx);

        // Assertion: The value from the English context should be returned
        assertEquals("fallback_en_value", template);

        // Verification: Verify that we tried to load all bundles in the chain
        verify(storage1, times(1)).loadBundle(deCtx);
        verify(storage1, times(1)).loadBundle(frCtx);
        verify(storage1, times(1)).loadBundle(enCtx);
    }

    @Test
    void getTemplate_withFallbackChain_shouldStopAtFirstMatch() {
        provider = new DefaultLocalizationProvider(
            Collections.singletonList(storage1),
            formatter,
            Arrays.asList(frCtx, enCtx) // Fallback: DE -> FR -> EN
        );

        when(storage1.loadBundle(deCtx)).thenReturn(Collections.emptyMap());
        when(storage1.loadBundle(frCtx)).thenReturn(Collections.singletonMap("key1", "fallback_fr_value"));
        // enCtx also has the key, but it should not be reached, so we don't mock it.

        String template = provider.getTemplate("key1", deCtx);

        assertEquals("fallback_fr_value", template);
        verify(storage1, times(1)).loadBundle(deCtx);
        verify(storage1, times(1)).loadBundle(frCtx);
        // enCtx should not be consulted
        verify(storage1, never()).loadBundle(enCtx);
    }

    @Test
    void getTemplate_withNoFallback_shouldThrowException() {
        provider = new DefaultLocalizationProvider(Collections.singletonList(storage1), formatter, Collections.emptyList());
        when(storage1.loadBundle(deCtx)).thenReturn(Collections.emptyMap());

        assertThrows(MissingKeyException.class, () -> provider.getTemplate("key1", deCtx));
        verify(storage1, times(1)).loadBundle(deCtx);
    }

    @Test
    void getTemplate_withKeyNotInChain_shouldThrowException() {
        provider = new DefaultLocalizationProvider(
            Collections.singletonList(storage1),
            formatter,
            Arrays.asList(frCtx, enCtx)
        );
        when(storage1.loadBundle(deCtx)).thenReturn(Collections.emptyMap());
        when(storage1.loadBundle(frCtx)).thenReturn(Collections.emptyMap());
        when(storage1.loadBundle(enCtx)).thenReturn(Collections.emptyMap());

        assertThrows(MissingKeyException.class, () -> provider.getTemplate("key1", deCtx));

        verify(storage1, times(1)).loadBundle(deCtx);
        verify(storage1, times(1)).loadBundle(frCtx);
        verify(storage1, times(1)).loadBundle(enCtx);
    }

    @Test
    void getTemplate_withDuplicateContextInChain_shouldNotReload() {
        // Fallback chain: DE -> FR -> DE (duplicate)
        provider = new DefaultLocalizationProvider(
            Collections.singletonList(storage1),
            formatter,
            Arrays.asList(frCtx, deCtx)
        );
        when(storage1.loadBundle(deCtx)).thenReturn(Collections.emptyMap());
        when(storage1.loadBundle(frCtx)).thenReturn(Collections.singletonMap("key1", "fallback_fr_value"));

        String template = provider.getTemplate("key1", deCtx);

        assertEquals("fallback_fr_value", template);
        // deCtx is the primary context, it should be loaded once.
        // The duplicate in the fallback chain should be skipped.
        verify(storage1, times(1)).loadBundle(deCtx);
        verify(storage1, times(1)).loadBundle(frCtx);
    }

    @Test
    void getTemplate_withMissingKey_shouldThrowException() {
        provider = new DefaultLocalizationProvider(Collections.singletonList(storage1), formatter, null);
        when(storage1.loadBundle(enCtx)).thenReturn(Collections.emptyMap());
        
        assertThrows(MissingKeyException.class, () -> provider.getTemplate("key1", enCtx));
    }

    @Test
    void getBundle_shouldCacheResult() {
        provider = new DefaultLocalizationProvider(Collections.singletonList(storage1), formatter, null);
        when(storage1.loadBundle(enCtx)).thenReturn(Collections.singletonMap("key1", "value1"));

        // First call - should trigger load
        provider.getTemplate("key1", enCtx);
        // Second call - should hit the cache
        provider.getTemplate("key1", enCtx);

        // Caffeine cache ensures that loadBundleForContext is called only once.
        verify(storage1, times(1)).loadBundle(enCtx);
    }
    
    @Test
    void render_shouldUseFormatter() {
        provider = new DefaultLocalizationProvider(Collections.singletonList(storage1), formatter, null);
        Map<String, Object> params = Collections.singletonMap("name", "Test");
        when(storage1.loadBundle(enCtx)).thenReturn(Collections.singletonMap("key1", "Hello, ${name}"));
        when(formatter.format("Hello, ${name}", params, enCtx)).thenReturn("Hello, Test");

        String result = provider.render("key1", params, enCtx);
        assertEquals("Hello, Test", result);
        verify(formatter, times(1)).format("Hello, ${name}", params, enCtx);
    }
} 