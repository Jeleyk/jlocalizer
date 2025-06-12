package io.jlocalizer.api;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

class LocalizationContextTest {

    @AfterEach
    void tearDown() {
        // Reset global context to default after each test
        LocalizationContext.setGlobal(new LocalizationContext(Locale.getDefault().getLanguage(), Locale.getDefault().getCountry()));
    }

    @Test
    void global_shouldReturnDefaultSystemContext() {
        LocalizationContext defaultContext = new LocalizationContext(Locale.getDefault().getLanguage(), Locale.getDefault().getCountry());
        assertEquals(defaultContext, LocalizationContext.global());
    }

    @Test
    void setGlobal_shouldChangeGlobalContext() {
        LocalizationContext newContext = new LocalizationContext("fr", "FR");
        LocalizationContext.setGlobal(newContext);
        assertEquals(newContext, LocalizationContext.global());
    }

    @Test
    void asLocale_shouldReturnCorrectLocale() {
        LocalizationContext contextWithRegion = new LocalizationContext("en", "US");
        assertEquals(new Locale("en", "US"), contextWithRegion.asLocale());

        LocalizationContext contextWithoutRegion = new LocalizationContext("de", null);
        assertEquals(new Locale("de"), contextWithoutRegion.asLocale());
    }

    @Test
    void equalsAndHashCode_shouldBehaveCorrectly() {
        LocalizationContext ctx1 = new LocalizationContext("en", "US");
        LocalizationContext ctx2 = new LocalizationContext("en", "US");
        LocalizationContext ctx3 = new LocalizationContext("en", "GB");

        assertEquals(ctx1, ctx2);
        assertNotEquals(ctx1, ctx3);
        assertEquals(ctx1.hashCode(), ctx2.hashCode());
        assertNotEquals(ctx1.hashCode(), ctx3.hashCode());
    }
} 