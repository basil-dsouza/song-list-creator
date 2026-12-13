package com.songlistcreator.core.application.song.arranger;

import com.songlistcreator.core.domain.song.SongArrangerConfigRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
public class SongArrangerConfigDeleter {
    private final SongArrangerConfigRepository configRepository;

    public boolean deleteConfig(Long songId, Long configId) {
        return configRepository.findById(configId)
                .filter(existing -> songId != null && songId.equals(existing.getSongId()))
                .map(existing -> {
                    configRepository.deleteById(configId);
                    log.info("Deleted SongArrangerConfig [ID={}, SongID={}]", configId, songId);
                    return true;
                })
                .orElse(false);
    }
}
