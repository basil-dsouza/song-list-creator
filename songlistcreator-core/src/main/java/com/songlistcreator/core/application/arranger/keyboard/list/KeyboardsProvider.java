package com.songlistcreator.core.application.arranger.keyboard.list;

import com.songlistcreator.core.domain.arranger.Keyboard;
import com.songlistcreator.core.domain.arranger.KeyboardRepository;
import com.songlistcreator.core.domain.arranger.KeyboardStyleRepository;
import com.songlistcreator.core.domain.arranger.VoiceRepository;
import com.songlistcreator.core.domain.song.SongArrangerConfigRepository;
import lombok.RequiredArgsConstructor;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public class KeyboardsProvider {
    private final KeyboardRepository keyboardRepository;
    private final KeyboardStyleRepository styleRepository;
    private final VoiceRepository voiceRepository;
    private final SongArrangerConfigRepository songArrangerConfigRepository;

    public List<Keyboard> listKeyboards() {
        return keyboardRepository.findAll().stream()
                .sorted(Comparator.comparing(Keyboard::getModel, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
                .collect(Collectors.toList());
    }

    public List<KeyboardSummaryDTO> listKeyboardSummaries() {
        return listKeyboards().stream()
                .map(kb -> KeyboardSummaryDTO.builder()
                        .keyboard(kb)
                        .styleCount(styleRepository.findByKeyboardId(kb.getId()).size())
                        .voiceCount(voiceRepository.findByKeyboardId(kb.getId()).size())
                        .songConfigCount(songArrangerConfigRepository.countByKeyboardId(kb.getId()))
                        .build())
                .collect(Collectors.toList());
    }
}
