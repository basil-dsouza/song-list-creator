package com.songlistcreator.core.application.arranger.voice.update;

import com.songlistcreator.core.domain.arranger.Voice;
import com.songlistcreator.core.domain.arranger.VoiceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.Optional;

@Slf4j
@RequiredArgsConstructor
public class VoiceUpdater {
    private final VoiceRepository voiceRepository;

    public Optional<Voice> updateVoice(Long keyboardId, Long voiceId, Voice updated) {
        if (updated == null || isBlank(updated.getName()) || isBlank(updated.getBankCategory())) {
            throw new IllegalArgumentException("Voice name and bankCategory are required.");
        }

        return voiceRepository.findById(voiceId)
                .filter(existing -> keyboardId != null && keyboardId.equals(existing.getKeyboardId()))
                .map(existing -> {
                    existing.setSlotNumber(updated.getSlotNumber());
                    existing.setBankCategory(updated.getBankCategory().trim());
                    existing.setBankPage(updated.getBankPage());
                    existing.setName(updated.getName().trim());
                    existing.setVoiceType(updated.getVoiceType());
                    existing.setTags(updated.getTags());
                    existing.setNotes(updated.getNotes());
                    existing.setFavorite(updated.isFavorite());

                    Voice saved = voiceRepository.save(existing);
                    log.info("Updated Voice [ID={}, KeyboardID={}, Name='{}']", saved.getId(), keyboardId, saved.getName());
                    return saved;
                });
    }

    public Optional<Voice> updateFavorite(Long keyboardId, Long voiceId, boolean favorite) {
        return voiceRepository.findById(voiceId)
                .filter(existing -> keyboardId != null && keyboardId.equals(existing.getKeyboardId()))
                .map(existing -> {
                    existing.setFavorite(favorite);
                    Voice saved = voiceRepository.save(existing);
                    log.info("Updated Voice favorite [ID={}, KeyboardID={}, Favorite={}]", voiceId, keyboardId, favorite);
                    return saved;
                });
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
