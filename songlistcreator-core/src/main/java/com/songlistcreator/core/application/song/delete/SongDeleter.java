package com.songlistcreator.core.application.song.delete;

import com.songlistcreator.core.domain.song.SongArrangerConfigRepository;
import com.songlistcreator.core.domain.song.SongRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
public class SongDeleter {
    private final SongRepository songRepository;
    private final SongArrangerConfigRepository arrangerConfigRepository;

    public void deleteSong(Long id) {
        arrangerConfigRepository.deleteBySongId(id);
        songRepository.deleteById(id);
        log.info("Deleted Song [ID={}] and cascaded arranger configs", id);
    }
}
