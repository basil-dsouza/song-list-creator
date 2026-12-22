package com.songlistcreator.core.application.arranger.catalog;

import com.songlistcreator.core.domain.arranger.KeyboardStyle;
import com.songlistcreator.core.domain.arranger.Voice;

import java.util.Comparator;

public final class ArrangerComparators {

    public static final Comparator<Voice> VOICE_ORDER = Comparator
            .comparing(Voice::getSlotNumber, Comparator.nullsLast(Integer::compareTo))
            .thenComparing(Voice::getBankCategory, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER))
            .thenComparing(Voice::getName, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));

    public static final Comparator<KeyboardStyle> STYLE_ORDER = Comparator
            .comparing(KeyboardStyle::getSlotNumber, Comparator.nullsLast(Integer::compareTo))
            .thenComparing(KeyboardStyle::getBankCategory, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER))
            .thenComparing(KeyboardStyle::getName, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));

    private ArrangerComparators() {
    }
}
