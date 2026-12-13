package com.songlistcreator.core.application.arranger.catalog;

import com.songlistcreator.core.domain.arranger.Keyboard;
import com.songlistcreator.core.domain.arranger.KeyboardRepository;
import com.songlistcreator.core.domain.arranger.KeyboardStyle;
import com.songlistcreator.core.domain.arranger.KeyboardStyleRepository;
import com.songlistcreator.core.domain.arranger.OtsEntry;
import com.songlistcreator.core.domain.arranger.Voice;
import com.songlistcreator.core.domain.arranger.VoiceRepository;
import lombok.RequiredArgsConstructor;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public class ArrangerCatalogExporter {
    private final KeyboardRepository keyboardRepository;
    private final KeyboardStyleRepository styleRepository;
    private final VoiceRepository voiceRepository;

    private static final Comparator<Voice> VOICE_ORDER = Comparator
            .comparing(Voice::getSlotNumber, Comparator.nullsLast(Integer::compareTo))
            .thenComparing(Voice::getBankCategory, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER))
            .thenComparing(Voice::getName, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));

    private static final Comparator<KeyboardStyle> STYLE_ORDER = Comparator
            .comparing(KeyboardStyle::getSlotNumber, Comparator.nullsLast(Integer::compareTo))
            .thenComparing(KeyboardStyle::getBankCategory, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER))
            .thenComparing(KeyboardStyle::getName, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));

    public Optional<ArrangerCatalogPayload> exportCatalog(Long keyboardId) {
        return keyboardRepository.findById(keyboardId).map(kb -> {
            Keyboard cleanKeyboard = Keyboard.builder()
                    .manufacturer(kb.getManufacturer())
                    .model(kb.getModel())
                    .series(kb.getSeries())
                    .referenceUrl(kb.getReferenceUrl())
                    .notes(kb.getNotes())
                    .build();

            List<Voice> cleanVoices = voiceRepository.findByKeyboardId(keyboardId).stream()
                    .sorted(VOICE_ORDER)
                    .map(v -> Voice.builder()
                            .slotNumber(v.getSlotNumber())
                            .bankCategory(v.getBankCategory())
                            .bankPage(v.getBankPage())
                            .name(v.getName())
                            .voiceType(v.getVoiceType())
                            .tags(v.getTags())
                            .notes(v.getNotes())
                            .build())
                    .collect(Collectors.toList());

            List<KeyboardStyle> cleanStyles = styleRepository.findByKeyboardId(keyboardId).stream()
                    .sorted(STYLE_ORDER)
                    .map(s -> KeyboardStyle.builder()
                            .slotNumber(s.getSlotNumber())
                            .bankCategory(s.getBankCategory())
                            .bankPage(s.getBankPage())
                            .name(s.getName())
                            .styleClass(s.getStyleClass())
                            .genre(s.getGenre())
                            .subGenre(s.getSubGenre())
                            .timeSig(s.getTimeSig())
                            .feel(s.getFeel())
                            .defaultBpm(s.getDefaultBpm())
                            .bpmMin(s.getBpmMin())
                            .bpmMax(s.getBpmMax())
                            .energyTags(s.getEnergyTags())
                            .notes(s.getNotes())
                            .otsEntries(cleanOts(s.getOtsEntries()))
                            .build())
                    .collect(Collectors.toList());

            return ArrangerCatalogPayload.builder()
                    .keyboard(cleanKeyboard)
                    .voices(cleanVoices)
                    .styles(cleanStyles)
                    .build();
        });
    }

    private List<OtsEntry> cleanOts(List<OtsEntry> entries) {
        if (entries == null) {
            return Collections.emptyList();
        }
        return entries.stream()
                .map(e -> OtsEntry.builder()
                        .slot(e.getSlot())
                        .part(e.getPart())
                        .voiceName(e.getVoiceName())
                        .build())
                .collect(Collectors.toList());
    }
}
