package com.songlistcreator.core.application.arranger.style.update;

import com.songlistcreator.core.application.arranger.style.ArrangerStyleValidator;
import com.songlistcreator.core.domain.arranger.KeyboardStyle;
import com.songlistcreator.core.domain.arranger.KeyboardStyleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.Optional;

@Slf4j
@RequiredArgsConstructor
public class KeyboardStyleUpdater {
    private final KeyboardStyleRepository styleRepository;

    public Optional<KeyboardStyle> updateStyle(Long keyboardId, Long styleId, KeyboardStyle updated) {
        if (updated == null || isBlank(updated.getName()) || isBlank(updated.getBankCategory()) || isBlank(updated.getGenre())) {
            throw new IllegalArgumentException("Style name, bankCategory, and genre are required.");
        }
        ArrangerStyleValidator.validateOrThrow(updated);

        return styleRepository.findById(styleId)
                .filter(existing -> keyboardId != null && keyboardId.equals(existing.getKeyboardId()))
                .map(existing -> {
                    existing.setSlotNumber(updated.getSlotNumber());
                    existing.setBankCategory(updated.getBankCategory().trim());
                    existing.setBankPage(updated.getBankPage());
                    existing.setName(updated.getName().trim());
                    existing.setStyleClass(updated.getStyleClass());
                    existing.setGenre(updated.getGenre().trim());
                    existing.setSubGenre(updated.getSubGenre());
                    existing.setTimeSig(updated.getTimeSig());
                    existing.setFeel(updated.getFeel());
                    existing.setDefaultBpm(updated.getDefaultBpm());
                    existing.setBpmMin(updated.getBpmMin());
                    existing.setBpmMax(updated.getBpmMax());
                    existing.setEnergyTags(updated.getEnergyTags());
                    existing.setNotes(updated.getNotes());
                    existing.setOtsEntries(updated.getOtsEntries());
                    existing.setFavorite(updated.isFavorite());

                    KeyboardStyle saved = styleRepository.save(existing);
                    log.info("Updated KeyboardStyle [ID={}, KeyboardID={}, Name='{}']", saved.getId(), keyboardId, saved.getName());
                    return saved;
                });
    }

    public Optional<KeyboardStyle> updateFavorite(Long keyboardId, Long styleId, boolean favorite) {
        return styleRepository.findById(styleId)
                .filter(existing -> keyboardId != null && keyboardId.equals(existing.getKeyboardId()))
                .map(existing -> {
                    existing.setFavorite(favorite);
                    KeyboardStyle saved = styleRepository.save(existing);
                    log.info("Updated KeyboardStyle favorite [ID={}, KeyboardID={}, Favorite={}]", styleId, keyboardId, favorite);
                    return saved;
                });
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
