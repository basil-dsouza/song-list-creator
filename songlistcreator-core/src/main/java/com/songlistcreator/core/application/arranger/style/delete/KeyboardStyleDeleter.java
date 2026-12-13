package com.songlistcreator.core.application.arranger.style.delete;

import com.songlistcreator.core.domain.arranger.KeyboardStyleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
public class KeyboardStyleDeleter {
    private final KeyboardStyleRepository styleRepository;

    public boolean deleteStyle(Long keyboardId, Long styleId) {
        return styleRepository.findById(styleId)
                .filter(existing -> keyboardId != null && keyboardId.equals(existing.getKeyboardId()))
                .map(existing -> {
                    styleRepository.deleteById(styleId);
                    log.info("Deleted KeyboardStyle [ID={}, KeyboardID={}]", styleId, keyboardId);
                    return true;
                })
                .orElse(false);
    }
}
