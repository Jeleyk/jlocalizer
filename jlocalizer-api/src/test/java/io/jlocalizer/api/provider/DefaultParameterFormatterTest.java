package io.jlocalizer.api.provider;

import io.jlocalizer.api.LocalizationContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DefaultParameterFormatterTest {

    private DefaultParameterFormatter formatter;
    private LocalizationContext context;

    @BeforeEach
    void setUp() {
        formatter = new DefaultParameterFormatter();
        context = new LocalizationContext("en", "US");
    }

    @Test
    void format_withNoParams_shouldReturnTemplate() {
        String template = "Hello, world!";
        String result = formatter.format(template, Collections.emptyMap(), context);
        assertEquals(template, result);
    }

    @Test
    void format_withOneParam_shouldReplace() {
        String template = "Hello, ${name}!";
        Map<String, Object> params = Collections.singletonMap("name", "Alice");
        String result = formatter.format(template, params, context);
        assertEquals("Hello, Alice!", result);
    }

    @Test
    void format_withMultipleParams_shouldReplaceAll() {
        String template = "User ${name} from ${city}.";
        Map<String, Object> params = new HashMap<>();
        params.put("name", "Bob");
        params.put("city", "New York");
        String result = formatter.format(template, params, context);
        assertEquals("User Bob from New York.", result);
    }

    @Test
    void format_withMissingParam_shouldNotReplace() {
        String template = "Hello, ${name}!";
        String result = formatter.format(template, Collections.emptyMap(), context);
        assertEquals("Hello, ${name}!", result);
    }

    @Test
    void format_withNumberParam_shouldConvertToString() {
        String template = "Value: ${number}";
        Map<String, Object> params = Collections.singletonMap("number", 123);
        String result = formatter.format(template, params, context);
        assertEquals("Value: 123", result);
    }
} 