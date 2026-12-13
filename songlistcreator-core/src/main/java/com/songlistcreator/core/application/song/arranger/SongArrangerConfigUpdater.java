package com.songlistcreator.core.application.song.arranger;

import com.songlistcreator.core.domain.arranger.KeyboardRepository;
import com.songlistcreator.core.domain.song.SongArrangerConfig;
import com.songlistcreator.core.domain.song.SongArrangerConfigRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;

@Slf4j
@RequiredArgsConstructor
public class SongArrangerConfigUpdater {
    private final KeyboardRepository keyboardRepository;
    private final SongArrangerConfigRepository configRepository;

    public Optional<SongArrangerConfig> updateConfig(Long songId, Long configId, SongArrangerConfig updated) {
        if (updated == null || updated.getKeyboardId() == null
                || keyboardRepository.findById(updated.getKeyboardId()).isEmpty()) {
            throw new IllegalArgumentException("Keyboard not found: " + (updated != null ? updated.getKeyboardId() : null));
        }
        SongArrangerConfigCreator.validateOtsSlot(updated.getOtsSlot());

        return configRepository.findById(configId)
                .filter(existing -> songId != null && songId.equals(existing.getSongId()))
                .map(existing -> {
                    List<SongArrangerConfig> existingForSong = configRepository.findBySongId(songId);
                    List<SongArrangerConfig> siblings = new ArrayList<>();
                    for (SongArrangerConfig c : existingForSong) {
                        if (!configId.equals(c.getId()) && updated.getKeyboardId().equals(c.getKeyboardId())) {
                            siblings.add(c);
                        }
                    }

                    boolean shouldBeDefault = updated.isDefault() || siblings.isEmpty();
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
