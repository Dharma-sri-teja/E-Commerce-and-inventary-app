package com.kestrelcommerce.platform.catalog;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

public final class SlugUtils {

    private static final Pattern NON_ALNUM = Pattern.compile("[^a-z0-9]+");
    private static final Pattern TRIM_HYPHENS = Pattern.compile("(^-+|-+$)");

    private SlugUtils() {
    }

    public static String toSlug(String raw, String fallback) {
        String source = (raw != null && !raw.isBlank()) ? raw : fallback;
        String normalized = Normalizer.normalize(source, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                .toLowerCase(Locale.ROOT);
        String slug = NON_ALNUM.matcher(normalized).replaceAll("-");
        slug = TRIM_HYPHENS.matcher(slug).replaceAll("");
        return slug.isBlank() ? "item" : slug;
    }
}
