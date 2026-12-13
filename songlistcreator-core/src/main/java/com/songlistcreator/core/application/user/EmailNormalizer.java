package com.songlistcreator.core.application.user;

import java.util.Locale;

public final class EmailNormalizer {

    private EmailNormalizer() {
    }

    public static String normalize(String email) {
        if (email == null) {
            return null;
        }
        String trimmed = email.trim();
        return trimmed.isEmpty() ? null : trimmed.toLowerCase(Locale.ROOT);
    }

    public static String normalizeAndValidate(String email) {
        String normalized = normalize(email);
        if (normalized == null) {
            throw new IllegalArgumentException("Email is required");
        }
        for (int i = 0; i < normalized.length(); i++) {
            if (Character.isWhitespace(normalized.charAt(i))) {
                throw new IllegalArgumentException("Email must not contain whitespace");
            }
        }
        int atIndex = normalized.indexOf('@');
        if (atIndex <= 0 || atIndex != normalized.lastIndexOf('@') || atIndex == normalized.length() - 1) {
            throw new IllegalArgumentException("Invalid email format");
        }
        String domain = normalized.substring(atIndex + 1);
        int dotIndex = domain.indexOf('.');
        if (dotIndex <= 0 || dotIndex == domain.length() - 1 || domain.startsWith(".") || domain.endsWith(".")) {
            throw new IllegalArgumentException("Invalid email domain");
        }
        return normalized;
    }
}
