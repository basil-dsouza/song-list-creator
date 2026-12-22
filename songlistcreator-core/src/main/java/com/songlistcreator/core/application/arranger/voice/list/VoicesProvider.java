package com.songlistcreator.core.application.arranger.voice.list;

import com.songlistcreator.core.application.arranger.catalog.ArrangerComparators;
import com.songlistcreator.core.domain.arranger.Voice;
import com.songlistcreator.core.domain.arranger.VoiceRepository;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public class VoicesProvider {
    private final VoiceRepository voiceRepository;

    public List<Voice> listVoices(Long keyboardId) {
        return voiceRepository.findByKeyboardId(keyboardId).stream()
                .sorted(ArrangerComparators.VOICE_ORDER)
                .collect(Collectors.toList());
    }
}
