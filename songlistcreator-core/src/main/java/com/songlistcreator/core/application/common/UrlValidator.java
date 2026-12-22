package com.songlistcreator.core.application.common;

import java.net.URI;
import java.util.Locale;

public final class UrlValidator {

    private UrlValidator() {
    }

    public static String validateAndNormalize(String url) {
        if (url == null) {
            return null;
        }
        String trimmed = url.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        URI uri;
        try {
            uri = URI.create(trimmed);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Reference URL must be a valid http:// or https:// URL.", e);
        }
        String scheme = uri.getScheme();
        if (scheme == null) {
            throw new IllegalArgumentException("Reference URL must be a valid http:// or https:// URL.");
        }
        String normalizedScheme = scheme.toLowerCase(Locale.ROOT);
        if (!"http".equals(normalizedScheme) && !"https".equals(normalizedScheme)) {
            throw new IllegalArgumentException("Reference URL must be a valid http:// or https:// URL.");
        }
        String host = uri.getHost();
        if (host == null || host.isBlank()) {
            throw new IllegalArgumentException("Reference URL must be a valid http:// or https:// URL.");
        }
        return trimmed;
    }
}
