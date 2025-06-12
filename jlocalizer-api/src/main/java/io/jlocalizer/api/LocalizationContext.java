package io.jlocalizer.api;

import java.util.Locale;
import java.util.Objects;

public final class LocalizationContext {

    private static final ThreadLocal<LocalizationContext> GLOBAL = ThreadLocal.withInitial(
        () -> new LocalizationContext(Locale.getDefault().getLanguage(), Locale.getDefault().getCountry())
    );

    private final String language;
    private final String region;

    public LocalizationContext(String language, String region) {
        this.language = Objects.requireNonNull(language);
        this.region = region;
    }

    public static LocalizationContext global() {
        return GLOBAL.get();
    }

    public static void setGlobal(LocalizationContext context) {
        GLOBAL.set(Objects.requireNonNull(context));
    }

    public Locale asLocale() {
        return region != null ? new Locale(language, region) : new Locale(language);
    }
    
    public String getLanguage() {
        return language;
    }

    public String getRegion() {
        return region;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        LocalizationContext that = (LocalizationContext) o;
        return language.equals(that.language) && Objects.equals(region, that.region);
    }

    @Override
    public int hashCode() {
        return Objects.hash(language, region);
    }

    @Override
    public String toString() {
        return "LocalizationContext{" +
               "language='" + language + '\'' +
               ", region='" + region + '\'' +
               '}';
    }
} 