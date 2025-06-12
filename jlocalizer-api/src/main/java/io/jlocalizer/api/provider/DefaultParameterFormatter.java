package io.jlocalizer.api.provider;

import io.jlocalizer.api.LocalizationContext;
import io.jlocalizer.api.spi.ParameterFormatter;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class DefaultParameterFormatter implements ParameterFormatter {

    private static final Pattern PATTERN = Pattern.compile("\\$\\{([^}]+)}");

    @Override
    public String format(String template, Map<String, Object> params, LocalizationContext ctx) {
        if (params == null || params.isEmpty()) {
            return template;
        }
        StringBuffer sb = new StringBuffer();
        Matcher matcher = PATTERN.matcher(template);
        while (matcher.find()) {
            String key = matcher.group(1);
            Object value = params.get(key);
            String replacement = value != null ? String.valueOf(value) : matcher.group(0);
            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }
} 