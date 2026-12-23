package com.songlistcreator.core.application.arranger.keyboard;

import com.songlistcreator.core.domain.arranger.Keyboard;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class KeyboardCapabilitiesValidator {
    public static final int MAX_OTS_COUNT = 4;

    private KeyboardCapabilitiesValidator() {
    }

    public static void validateOtsCount(Integer otsCount) {
        if (otsCount != null && (otsCount < 0 || otsCount > MAX_OTS_COUNT)) {
            throw new IllegalArgumentException("otsCount must be between 0 and " + MAX_OTS_COUNT + ".");
        }
    }

    public static int effectiveOtsCount(Keyboard keyboard) {
        return keyboard != null && keyboard.getOtsCount() != null
                ? keyboard.getOtsCount()
                : MAX_OTS_COUNT;
    }

    public static List<String> cleanList(List<String> items) {
        if (items == null || items.isEmpty()) {
            return null;
        }
        Set<String> seenLower = new LinkedHashSet<>();
        List<String> cleaned = new ArrayList<>();
        for (String item : items) {
            if (item == null) {
                continue;
            }
            String trimmed = item.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            if (seenLower.add(trimmed.toLowerCase(Locale.ROOT))) {
                cleaned.add(trimmed);
            }
        }
        return cleaned.isEmpty() ? null : cleaned;
    }
}
