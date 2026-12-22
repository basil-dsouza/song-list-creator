package com.songlistcreator.core.application.song.create;

import com.songlistcreator.core.application.common.UrlValidator;
import com.songlistcreator.core.application.song.tags.SongTagNormalizer;
import com.songlistcreator.core.application.user.EmailNormalizer;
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
        return createSong(song, userId, null);
    }

    public Song createSong(Song song, String userId, String actorEmail) {
        song.setId(null);
        song.setUserId(userId);
        song.setReferenceUrl(UrlValidator.validateAndNormalize(song.getReferenceUrl()));
        song.setTimeSignature(SongTagNormalizer.trimToNull(song.getTimeSignature()));
        song.setTempo(SongTagNormalizer.trimToNull(song.getTempo()));

        if (song.getTags() != null && !song.getTags().isEmpty()) {
            List<Song> library = songRepository.findByUserId(userId);
            song.setTags(SongTagNormalizer.normalizeForLibrary(song.getTags(), library, null));
        }

        song.setCreated(new Date());
        song.setModified(new Date());
        String normalizedActor = EmailNormalizer.normalize(actorEmail);
        if (normalizedActor != null) {
            song.setCreatedBy(normalizedActor);
            song.setModifiedBy(normalizedActor);
        }
        Song saved = songRepository.save(song);
        log.info("Created Song [ID={}, Name='{}', User='{}', Actor='{}']", saved.getId(), saved.getTitle(), userId, normalizedActor);
        return saved;
    }
}
