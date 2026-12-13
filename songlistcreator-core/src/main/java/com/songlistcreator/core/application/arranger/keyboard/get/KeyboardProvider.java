package com.songlistcreator.core.application.arranger.keyboard.get;

import com.songlistcreator.core.domain.arranger.Keyboard;
import com.songlistcreator.core.domain.arranger.KeyboardRepository;
import lombok.RequiredArgsConstructor;

import java.util.Optional;

@RequiredArgsConstructor
public class KeyboardProvider {
    private final KeyboardRepository keyboardRepository;

    public Optional<Keyboard> getKeyboard(Long id) {
        return keyboardRepository.findById(id);
    }
}
