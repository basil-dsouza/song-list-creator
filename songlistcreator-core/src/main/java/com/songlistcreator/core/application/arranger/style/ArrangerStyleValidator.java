package com.songlistcreator.core.application.arranger.style;

import com.songlistcreator.core.domain.arranger.KeyboardStyle;
import com.songlistcreator.core.domain.arranger.OtsEntry;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class ArrangerStyleValidator {

    public static final int MAX_OTS_PER_STYLE = 32;

    private ArrangerStyleValidator() {
    }

    public static void validateOrThrow(KeyboardStyle style) {
        List<String> errors = new ArrayList<>();
        validate(style, "Style", errors);
        if (!errors.isEmpty()) {
            throw new IllegalArgumentException(String.join(" ", errors));
        }
    }

    public static void validate(KeyboardStyle style, String label, List<String> errors) {
        if (style == null) {
            errors.add(label + ": style payload is required.");
            return;
        }
        if (style.getSlotNumber() != null && style.getSlotNumber() <= 0) {
            errors.add(label + ": 'slotNumber' must be positive.");
        }
        validateBpm(style, label, errors);
        validateOts(style, label, errors);
    }

    private static void validateBpm(KeyboardStyle style, String label, List<String> errors) {
        Integer def = style.getDefaultBpm();
        Integer min = style.getBpmMin();
        Integer max = style.getBpmMax();

        if (def != null && def <= 0) {
            errors.add(label + ": 'defaultBpm' must be positive.");
        }
        if (min != null && min <= 0) {
            errors.add(label + ": 'bpmMin' must be positive.");
        }
        if (max != null && max <= 0) {
            errors.add(label + ": 'bpmMax' must be positive.");
        }
        if (min != null && max != null && min > max) {
            errors.add(label + ": 'bpmMin' (" + min + ") cannot exceed 'bpmMax' (" + max + ").");
        }
        if (def != null && min != null && def < min) {
            errors.add(label + ": 'defaultBpm' (" + def + ") cannot be below 'bpmMin' (" + min + ").");
        }
        if (def != null && max != null && def > max) {
            errors.add(label + ": 'defaultBpm' (" + def + ") cannot exceed 'bpmMax' (" + max + ").");
        }
    }

    private static void validateOts(KeyboardStyle style, String label, List<String> errors) {
        List<OtsEntry> entries = style.getOtsEntries();
        if (entries == null || entries.isEmpty()) {
            return;
        }
        if (entries.size() > MAX_OTS_PER_STYLE) {
            errors.add(label + ": too many OTS entries (max " + MAX_OTS_PER_STYLE + ").");
            return;
        }
        Set<String> seenSlotParts = new HashSet<>();
        for (OtsEntry entry : entries) {
            if (entry == null) {
                errors.add(label + ": null OTS entry.");
                continue;
            }
            if (entry.getSlot() < 1 || entry.getSlot() > 4) {
                errors.add(label + ": OTS slot must be between 1 and 4 (got " + entry.getSlot() + ").");
            }
            if (isBlank(entry.getVoiceName())) {
                errors.add(label + ": OTS slot " + entry.getSlot() + " requires a non-empty 'voiceName'.");
                continue;
            }
            String normPart = isBlank(entry.getPart()) ? "" : entry.getPart().trim().toUpperCase(Locale.ROOT);
            String slotPartKey = entry.getSlot() + "|" + normPart;
            if (!seenSlotParts.add(slotPartKey)) {
                errors.add(label + ": duplicate OTS entry for slot " + entry.getSlot()
                        + (normPart.isEmpty() ? "" : " part " + normPart) + ".");
            }
        }
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
