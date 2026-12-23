package com.songlistcreator.core.application.song.arranger;

import com.songlistcreator.core.application.arranger.keyboard.KeyboardCapabilitiesValidator;
import com.songlistcreator.core.domain.arranger.Keyboard;
import com.songlistcreator.core.domain.arranger.KeyboardRepository;
import com.songlistcreator.core.domain.song.ConfigVoice;
import com.songlistcreator.core.domain.song.SongArrangerConfig;
import com.songlistcreator.core.domain.song.SongArrangerConfigRepository;
import com.songlistcreator.core.domain.song.SongRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Slf4j
@RequiredArgsConstructor
public class SongArrangerConfigCreator {
    private final SongRepository songRepository;
    private final KeyboardRepository keyboardRepository;
    private final SongArrangerConfigRepository configRepository;

    public SongArrangerConfig createConfig(Long songId, SongArrangerConfig config) {
        if (songId == null || songRepository.findById(songId).isEmpty()) {
            throw new IllegalArgumentException("Song not found: " + songId);
        }
        if (config == null || config.getKeyboardId() == null) {
            throw new IllegalArgumentException("Keyboard not found: " + (config != null ? config.getKeyboardId() : null));
        }
        Keyboard keyboard = keyboardRepository.findById(config.getKeyboardId())
                .orElseThrow(() -> new IllegalArgumentException("Keyboard not found: " + config.getKeyboardId()));
        validateOtsSlot(config.getOtsSlot(), keyboard);

        boolean shouldBeDefault = resolveDefaultAndUnsetSiblings(
                configRepository, songId, config.getKeyboardId(), null, config.isDefault());

        Date now = new Date();
        config.setId(null);
        config.setSongId(songId);
        config.setDefault(shouldBeDefault);
        config.setLabel(trimToNull(config.getLabel()));
        config.setTempo(trimToNull(config.getTempo()));
        config.setRegistration(trimToNull(config.getRegistration()));
        config.setNotes(trimToNull(config.getNotes()));
        config.setVoices(cleanVoices(config.getVoices()));
        config.setCreated(now);
        config.setModified(now);

        SongArrangerConfig saved = configRepository.save(config);
        log.info("Created SongArrangerConfig [ID={}, SongID={}, KeyboardID={}, Default={}]",
                saved.getId(), songId, saved.getKeyboardId(), saved.isDefault());
        return saved;
    }

    static boolean resolveDefaultAndUnsetSiblings(
            SongArrangerConfigRepository configRepository,
            Long songId,
            Long keyboardId,
            Long excludeConfigId,
            boolean requestedDefault) {
        List<SongArrangerConfig> existingForSong = configRepository.findBySongId(songId);
        List<SongArrangerConfig> siblings = new ArrayList<>();
        for (SongArrangerConfig c : existingForSong) {
            if ((excludeConfigId == null || !excludeConfigId.equals(c.getId()))
                    && keyboardId.equals(c.getKeyboardId())) {
                siblings.add(c);
            }
        }

        boolean shouldBeDefault = requestedDefault || siblings.isEmpty();
        if (shouldBeDefault && !siblings.isEmpty()) {
            List<SongArrangerConfig> toUnset = new ArrayList<>();
            for (SongArrangerConfig sibling : siblings) {
                if (sibling.isDefault()) {
                    sibling.setDefault(false);
                    toUnset.add(sibling);
                }
            }
            if (!toUnset.isEmpty()) {
                configRepository.saveAll(toUnset);
            }
        }
        return shouldBeDefault;
    }

    static void validateOtsSlot(Integer otsSlot, Keyboard keyboard) {
        if (otsSlot == null) {
            return;
        }
        int maxOts = KeyboardCapabilitiesValidator.effectiveOtsCount(keyboard);
        if (maxOts == 0) {
            throw new IllegalArgumentException("Keyboard '" + keyboard.getModel() + "' does not support OTS slots.");
        }
        if (otsSlot < 1 || otsSlot > maxOts) {
            throw new IllegalArgumentException(
                    "otsSlot must be between 1 and " + maxOts + " for " + keyboard.getModel() + ".");
        }
    }

    static List<ConfigVoice> cleanVoices(List<ConfigVoice> voices) {
        if (voices == null || voices.isEmpty()) {
            return new ArrayList<>();
        }
        List<ConfigVoice> cleaned = new ArrayList<>();
        for (ConfigVoice v : voices) {
            if (v != null && v.getVoiceName() != null && !v.getVoiceName().trim().isEmpty()) {
                cleaned.add(ConfigVoice.builder()
                        .part(trimToNull(v.getPart()))
                        .voiceId(v.getVoiceId())
                        .voiceName(v.getVoiceName().trim())
                        .build());
            }
        }
        return cleaned;
    }

    static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
