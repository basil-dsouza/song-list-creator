package com.songlistcreator.core.application.arranger.keyboard.create;

import com.songlistcreator.core.application.arranger.keyboard.KeyboardCapabilitiesValidator;
import com.songlistcreator.core.application.common.UrlValidator;
import com.songlistcreator.core.domain.arranger.Keyboard;
import com.songlistcreator.core.domain.arranger.KeyboardRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.Date;

@Slf4j
@RequiredArgsConstructor
public class KeyboardCreator {
    private final KeyboardRepository keyboardRepository;

    public Keyboard createKeyboard(Keyboard keyboard) {
        if (keyboard == null || keyboard.getModel() == null || keyboard.getModel().trim().isEmpty()) {
            throw new IllegalArgumentException("Keyboard model is required.");
        }

        String normalizedModel = keyboard.getModel().trim();
        if (keyboardRepository.findByModelIgnoreCase(normalizedModel).isPresent()) {
            throw new IllegalArgumentException("A keyboard with model '" + normalizedModel + "' already exists.");
        }

        String normalizedUrl = UrlValidator.validateAndNormalize(keyboard.getReferenceUrl());
        KeyboardCapabilitiesValidator.validateOtsCount(keyboard.getOtsCount());

        Date now = new Date();
        keyboard.setId(null);
        keyboard.setModel(normalizedModel);
        keyboard.setReferenceUrl(normalizedUrl);
        keyboard.setStyleSections(KeyboardCapabilitiesValidator.cleanList(keyboard.getStyleSections()));
        keyboard.setVoiceParts(KeyboardCapabilitiesValidator.cleanList(keyboard.getVoiceParts()));
        keyboard.setCreated(now);
        keyboard.setModified(now);

        Keyboard saved = keyboardRepository.save(keyboard);
        log.info("Created Keyboard [ID={}, Model='{}']", saved.getId(), saved.getModel());
        return saved;
    }
}
