package com.songlistcreator.core.application.arranger.voice.list;

import com.songlistcreator.core.domain.arranger.Voice;
import com.songlistcreator.core.domain.arranger.VoiceRepository;
import lombok.RequiredArgsConstructor;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public class VoicesProvider {
    private final VoiceRepository voiceRepository;

    private static final Comparator<Voice> VOICE_ORDER = Comparator
            .comparing(Voice::getSlotNumber, Comparator.nullsLast(Integer::compareTo))
            .thenComparing(Voice::getBankCategory, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER))
            .thenComparing(Voice::getName, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));

    public List<Voice> listVoices(Long keyboardId) {
        return voiceRepository.findByKeyboardId(keyboardId).stream()
                .sorted(VOICE_ORDER)
                .collect(Collectors.toList());
    }
}
