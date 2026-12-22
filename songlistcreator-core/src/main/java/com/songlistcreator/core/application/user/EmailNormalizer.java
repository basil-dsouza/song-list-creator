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

    private static final int MAX_EMAIL_LENGTH = 254;

    public static String normalizeAndValidate(String email) {
        String normalized = normalize(email);
        if (normalized == null) {
            throw new IllegalArgumentException("Email is required");
        }
        if (normalized.length() > MAX_EMAIL_LENGTH) {
            throw new IllegalArgumentException("Email exceeds maximum length");
        }
        for (int i = 0; i < normalized.length(); i++) {
            char c = normalized.charAt(i);
            if (Character.isWhitespace(c) || c < 32 || c == 127) {
                throw new IllegalArgumentException("Email must not contain whitespace or control characters");
            }
        }
        int atIndex = normalized.indexOf('@');
        if (atIndex <= 0 || atIndex != normalized.lastIndexOf('@') || atIndex == normalized.length() - 1) {
            throw new IllegalArgumentException("Invalid email format");
        }
        String local = normalized.substring(0, atIndex);
        String domain = normalized.substring(atIndex + 1);
        if (local.startsWith(".") || local.endsWith(".") || local.contains("..")) {
            throw new IllegalArgumentException("Invalid email format");
        }
        int dotIndex = domain.indexOf('.');
        if (dotIndex <= 0 || dotIndex == domain.length() - 1
                || domain.startsWith(".") || domain.endsWith(".") || domain.contains("..")) {
            throw new IllegalArgumentException("Invalid email domain");
        }
        return normalized;
    }
}
