package com.songlistcreator.core.application.song.create;

import com.songlistcreator.core.domain.song.Song;
import com.songlistcreator.core.domain.song.SongRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import java.util.Date;

@Slf4j
@RequiredArgsConstructor
public class SongCreator {
    private final SongRepository songRepository;

    public Song createSong(Song song, String userId) {
        song.setUserId(userId);
        song.setCreated(new Date());
        song.setModified(new Date());
        Song saved = songRepository.save(song);
        log.info("Created Song [ID={}, Name='{}', User='{}']", saved.getId(), saved.getTitle(), userId);
        return saved;
    }
}
