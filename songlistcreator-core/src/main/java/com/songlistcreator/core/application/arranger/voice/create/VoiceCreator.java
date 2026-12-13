package com.songlistcreator.core.application.arranger.voice.create;

import com.songlistcreator.core.domain.arranger.KeyboardRepository;
import com.songlistcreator.core.domain.arranger.Voice;
import com.songlistcreator.core.domain.arranger.VoiceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
public class VoiceCreator {
    private final KeyboardRepository keyboardRepository;
    private final VoiceRepository voiceRepository;

    public Voice createVoice(Long keyboardId, Voice voice) {
        if (keyboardId == null || keyboardRepository.findById(keyboardId).isEmpty()) {
            throw new IllegalArgumentException("Keyboard not found: " + keyboardId);
        }
        if (voice == null || isBlank(voice.getName()) || isBlank(voice.getBankCategory())) {
            throw new IllegalArgumentException("Voice name and bankCategory are required.");
        }

        voice.setId(null);
        voice.setKeyboardId(keyboardId);
        voice.setName(voice.getName().trim());
        voice.setBankCategory(voice.getBankCategory().trim());

        Voice saved = voiceRepository.save(voice);
        log.info("Created Voice [ID={}, KeyboardID={}, Name='{}']", saved.getId(), keyboardId, saved.getName());
        return saved;
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
