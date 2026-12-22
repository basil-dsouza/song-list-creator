package com.songlistcreator.core.application.arranger.style.list;

import com.songlistcreator.core.application.arranger.catalog.ArrangerComparators;
import com.songlistcreator.core.domain.arranger.KeyboardStyle;
import com.songlistcreator.core.domain.arranger.KeyboardStyleRepository;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public class KeyboardStylesProvider {
    private final KeyboardStyleRepository styleRepository;

    public List<KeyboardStyle> listStyles(Long keyboardId) {
        return styleRepository.findByKeyboardId(keyboardId).stream()
                .sorted(ArrangerComparators.STYLE_ORDER)
                .collect(Collectors.toList());
    }
}
