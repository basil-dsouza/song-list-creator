package com.songlistcreator.core.application.song.create;

import com.songlistcreator.core.application.song.tags.SongTagNormalizer;
import com.songlistcreator.core.domain.song.Song;
import com.songlistcreator.core.domain.song.SongRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.Date;
import java.util.List;

@Slf4j
@RequiredArgsConstructor
public class SongCreator {
    private final SongRepository songRepository;

    public Song createSong(Song song, String userId) {
        song.setUserId(userId);
        song.setTimeSignature(SongTagNormalizer.trimToNull(song.getTimeSignature()));
        song.setTempo(SongTagNormalizer.trimToNull(song.getTempo()));

        if (song.getTags() != null && !song.getTags().isEmpty()) {
            List<Song> library = songRepository.findByUserId(userId);
            song.setTags(SongTagNormalizer.normalizeForLibrary(song.getTags(), library, null));
        }

        song.setCreated(new Date());
        song.setModified(new Date());
        Song saved = songRepository.save(song);
        log.info("Created Song [ID={}, Name='{}', User='{}']", saved.getId(), saved.getTitle(), userId);
        return saved;
    }
}
