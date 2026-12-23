package com.songlistcreator.core.application.arranger.keyboard.update;

import com.songlistcreator.core.application.arranger.keyboard.KeyboardCapabilitiesValidator;
import com.songlistcreator.core.application.common.UrlValidator;
import com.songlistcreator.core.domain.arranger.Keyboard;
import com.songlistcreator.core.domain.arranger.KeyboardRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.Date;
import java.util.Optional;

@Slf4j
@RequiredArgsConstructor
public class KeyboardUpdater {
    private final KeyboardRepository keyboardRepository;

    public Optional<Keyboard> updateKeyboard(Long id, Keyboard updated) {
        if (updated == null || updated.getModel() == null || updated.getModel().trim().isEmpty()) {
            throw new IllegalArgumentException("Keyboard model is required.");
        }

        String normalizedModel = updated.getModel().trim();
        String normalizedUrl = UrlValidator.validateAndNormalize(updated.getReferenceUrl());
        KeyboardCapabilitiesValidator.validateOtsCount(updated.getOtsCount());
        return keyboardRepository.findById(id).map(existing -> {
            keyboardRepository.findByModelIgnoreCase(normalizedModel)
                    .filter(conflict -> !conflict.getId().equals(id))
                    .ifPresent(conflict -> {
                        throw new IllegalArgumentException("A keyboard with model '" + normalizedModel + "' already exists.");
                    });

            existing.setManufacturer(updated.getManufacturer());
            existing.setModel(normalizedModel);
            existing.setSeries(updated.getSeries());
            existing.setReferenceUrl(normalizedUrl);
            existing.setNotes(updated.getNotes());
            existing.setStyleSections(KeyboardCapabilitiesValidator.cleanList(updated.getStyleSections()));
            existing.setOtsCount(updated.getOtsCount());
            existing.setVoiceParts(KeyboardCapabilitiesValidator.cleanList(updated.getVoiceParts()));
            existing.setModified(new Date());

            Keyboard saved = keyboardRepository.save(existing);
            log.info("Updated Keyboard [ID={}, Model='{}']", saved.getId(), saved.getModel());
            return saved;
        });
    }
}
