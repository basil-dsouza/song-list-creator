package com.songlistcreator.core.application.arranger.style.list;

import com.songlistcreator.core.domain.arranger.KeyboardStyle;
import com.songlistcreator.core.domain.arranger.KeyboardStyleRepository;
import lombok.RequiredArgsConstructor;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public class KeyboardStylesProvider {
    private final KeyboardStyleRepository styleRepository;

    private static final Comparator<KeyboardStyle> STYLE_ORDER = Comparator
            .comparing(KeyboardStyle::getSlotNumber, Comparator.nullsLast(Integer::compareTo))
            .thenComparing(KeyboardStyle::getBankCategory, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER))
            .thenComparing(KeyboardStyle::getName, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));

    public List<KeyboardStyle> listStyles(Long keyboardId) {
        return styleRepository.findByKeyboardId(keyboardId).stream()
                .sorted(STYLE_ORDER)
                .collect(Collectors.toList());
    }
}
