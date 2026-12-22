package com.songlistcreator.core.application.arranger.style.create;

import com.songlistcreator.core.application.arranger.style.ArrangerStyleValidator;
import com.songlistcreator.core.domain.arranger.KeyboardRepository;
import com.songlistcreator.core.domain.arranger.KeyboardStyle;
import com.songlistcreator.core.domain.arranger.KeyboardStyleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
public class KeyboardStyleCreator {
    private final KeyboardRepository keyboardRepository;
    private final KeyboardStyleRepository styleRepository;

    public KeyboardStyle createStyle(Long keyboardId, KeyboardStyle style) {
        if (keyboardId == null || keyboardRepository.findById(keyboardId).isEmpty()) {
            throw new IllegalArgumentException("Keyboard not found: " + keyboardId);
        }
        validateStyle(style);

        style.setId(null);
        style.setKeyboardId(keyboardId);
        style.setName(style.getName().trim());
        style.setBankCategory(style.getBankCategory().trim());
        style.setGenre(style.getGenre().trim());

        KeyboardStyle saved = styleRepository.save(style);
        log.info("Created KeyboardStyle [ID={}, KeyboardID={}, Name='{}']", saved.getId(), keyboardId, saved.getName());
        return saved;
    }

    private void validateStyle(KeyboardStyle style) {
        if (style == null || isBlank(style.getName()) || isBlank(style.getBankCategory()) || isBlank(style.getGenre())) {
            throw new IllegalArgumentException("Style name, bankCategory, and genre are required.");
        }
        ArrangerStyleValidator.validateOrThrow(style);
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
