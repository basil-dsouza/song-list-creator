package com.songlistcreator.core.application.arranger.voice.delete;

import com.songlistcreator.core.domain.arranger.VoiceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
public class VoiceDeleter {
    private final VoiceRepository voiceRepository;

    public boolean deleteVoice(Long keyboardId, Long voiceId) {
        return voiceRepository.findById(voiceId)
                .filter(existing -> keyboardId != null && keyboardId.equals(existing.getKeyboardId()))
                .map(existing -> {
                    voiceRepository.deleteById(voiceId);
                    log.info("Deleted Voice [ID={}, KeyboardID={}]", voiceId, keyboardId);
                    return true;
                })
                .orElse(false);
    }
}
