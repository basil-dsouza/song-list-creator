package com.songlistcreator.core.application.song.get;

import com.songlistcreator.core.domain.song.Song;
import com.songlistcreator.core.domain.song.SongRepository;
import lombok.RequiredArgsConstructor;
import java.util.Optional;

@RequiredArgsConstructor
public class SongProvider {
    private final SongRepository songRepository;

    public Optional<Song> getSong(Long id) {
        return songRepository.findById(id);
    }

    public java.util.List<Song> getSongs(java.util.List<Long> ids) {
        return songRepository.findByIds(ids);
    }
}
