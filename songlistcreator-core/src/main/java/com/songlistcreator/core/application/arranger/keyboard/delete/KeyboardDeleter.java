package com.songlistcreator.core.application.arranger.keyboard.delete;

import com.songlistcreator.core.domain.arranger.KeyboardRepository;
import com.songlistcreator.core.domain.arranger.KeyboardStyleRepository;
import com.songlistcreator.core.domain.arranger.VoiceRepository;
import com.songlistcreator.core.domain.song.SongArrangerConfigRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
public class KeyboardDeleter {
    private final KeyboardRepository keyboardRepository;
    private final KeyboardStyleRepository styleRepository;
    private final VoiceRepository voiceRepository;
    private final SongArrangerConfigRepository songArrangerConfigRepository;

    public void deleteKeyboard(Long id) {
        songArrangerConfigRepository.deleteByKeyboardId(id);
        styleRepository.deleteByKeyboardId(id);
        voiceRepository.deleteByKeyboardId(id);
        keyboardRepository.deleteById(id);
        log.info("Deleted Keyboard [ID={}] and cascaded styles, voices, and song arranger configs", id);
    }
}
