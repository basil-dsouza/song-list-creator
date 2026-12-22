package com.songlistcreator.core.application.song.arranger;

import com.songlistcreator.core.domain.song.SongArrangerConfig;
import com.songlistcreator.core.domain.song.SongArrangerConfigRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

@Slf4j
@RequiredArgsConstructor
public class SongArrangerConfigDeleter {
    private final SongArrangerConfigRepository configRepository;

    public boolean deleteConfig(Long songId, Long configId) {
        return configRepository.findById(configId)
                .filter(existing -> songId != null && songId.equals(existing.getSongId()))
                .map(existing -> {
                    boolean wasDefault = existing.isDefault();
                    Long keyboardId = existing.getKeyboardId();
                    configRepository.deleteById(configId);
                    if (wasDefault && keyboardId != null) {
                        List<SongArrangerConfig> remaining = configRepository.findBySongId(songId);
                        boolean hasDefault = false;
                        SongArrangerConfig firstSibling = null;
                        for (SongArrangerConfig c : remaining) {
                            if (keyboardId.equals(c.getKeyboardId())) {
                                if (firstSibling == null) {
                                    firstSibling = c;
                                }
                                if (c.isDefault()) {
                                    hasDefault = true;
                                    break;
                                }
                            }
                        }
                        if (!hasDefault && firstSibling != null) {
                            firstSibling.setDefault(true);
                            configRepository.save(firstSibling);
                            log.info("Promoted SongArrangerConfig [ID={}] to default for SongID={}, KeyboardID={}",
                                    firstSibling.getId(), songId, keyboardId);
                        }
                    }
                    log.info("Deleted SongArrangerConfig [ID={}, SongID={}]", configId, songId);
                    return true;
                })
                .orElse(false);
    }
}
