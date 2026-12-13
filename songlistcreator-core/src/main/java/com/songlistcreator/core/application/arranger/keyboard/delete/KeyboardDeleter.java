package com.songlistcreator.core.application.arranger.keyboard.delete;

import com.songlistcreator.core.domain.arranger.KeyboardRepository;
import com.songlistcreator.core.domain.arranger.KeyboardStyleRepository;
import com.songlistcreator.core.domain.arranger.VoiceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
public class KeyboardDeleter {
    private final KeyboardRepository keyboardRepository;
    private final KeyboardStyleRepository styleRepository;
    private final VoiceRepository voiceRepository;

    public void deleteKeyboard(Long id) {
        styleRepository.deleteByKeyboardId(id);
        voiceRepository.deleteByKeyboardId(id);
        keyboardRepository.deleteById(id);
        log.info("Deleted Keyboard [ID={}] and cascaded styles and voices", id);
    }
}
