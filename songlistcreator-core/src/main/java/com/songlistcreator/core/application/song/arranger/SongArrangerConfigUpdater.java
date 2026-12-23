package com.songlistcreator.core.application.song.arranger;

import com.songlistcreator.core.domain.arranger.Keyboard;
import com.songlistcreator.core.domain.arranger.KeyboardRepository;
import com.songlistcreator.core.domain.song.SongArrangerConfig;
import com.songlistcreator.core.domain.song.SongArrangerConfigRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.Date;
import java.util.Optional;

@Slf4j
@RequiredArgsConstructor
public class SongArrangerConfigUpdater {
    private final KeyboardRepository keyboardRepository;
    private final SongArrangerConfigRepository configRepository;

    public Optional<SongArrangerConfig> updateConfig(Long songId, Long configId, SongArrangerConfig updated) {
        if (updated == null || updated.getKeyboardId() == null) {
            throw new IllegalArgumentException("Keyboard not found: " + (updated != null ? updated.getKeyboardId() : null));
        }
        Keyboard keyboard = keyboardRepository.findById(updated.getKeyboardId())
                .orElseThrow(() -> new IllegalArgumentException("Keyboard not found: " + updated.getKeyboardId()));
        SongArrangerConfigCreator.validateOtsSlot(updated.getOtsSlot(), keyboard);

        return configRepository.findById(configId)
                .filter(existing -> songId != null && songId.equals(existing.getSongId()))
                .map(existing -> {
                    boolean shouldBeDefault = SongArrangerConfigCreator.resolveDefaultAndUnsetSiblings(
                            configRepository, songId, updated.getKeyboardId(), configId, updated.isDefault());

                    existing.setKeyboardId(updated.getKeyboardId());
                    existing.setLabel(SongArrangerConfigCreator.trimToNull(updated.getLabel()));
                    existing.setDefault(shouldBeDefault);
                    existing.setKeyboardStyleId(updated.getKeyboardStyleId());
                    existing.setOtsSlot(updated.getOtsSlot());
                    existing.setVoices(SongArrangerConfigCreator.cleanVoices(updated.getVoices()));
                    existing.setTempo(SongArrangerConfigCreator.trimToNull(updated.getTempo()));
                    existing.setRegistration(SongArrangerConfigCreator.trimToNull(updated.getRegistration()));
                    existing.setNotes(SongArrangerConfigCreator.trimToNull(updated.getNotes()));
                    existing.setModified(new Date());

                    SongArrangerConfig saved = configRepository.save(existing);
                    log.info("Updated SongArrangerConfig [ID={}, SongID={}, KeyboardID={}, Default={}]",
                            saved.getId(), songId, saved.getKeyboardId(), saved.isDefault());
                    return saved;
                });
    }
}
