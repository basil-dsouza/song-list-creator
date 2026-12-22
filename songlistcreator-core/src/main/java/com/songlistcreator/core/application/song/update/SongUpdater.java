package com.songlistcreator.core.application.song.update;

import com.songlistcreator.core.application.common.UrlValidator;
import com.songlistcreator.core.application.song.tags.SongTagNormalizer;
import com.songlistcreator.core.application.user.EmailNormalizer;
import com.songlistcreator.core.domain.song.Song;
import com.songlistcreator.core.domain.song.SongRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Slf4j
@RequiredArgsConstructor
public class SongUpdater {
    private final SongRepository songRepository;

    public Optional<Song> updateSong(Long id, Song song, String userId) {
        return updateSong(id, song, userId, null);
    }

    public Optional<Song> updateSong(Long id, Song song, String userId, String actorEmail) {
        String normalizedActor = EmailNormalizer.normalize(actorEmail);
        return songRepository.findById(id)
                .filter(existing -> Objects.equals(existing.getUserId(), userId))
                .map(existing -> {
                    song.setId(id);
                    song.setUserId(userId);
                    song.setTimeSignature(SongTagNormalizer.trimToNull(song.getTimeSignature()));
                    song.setTempo(SongTagNormalizer.trimToNull(song.getTempo()));

                    // Preserve untouched fields if not supplied by editor
                    if (song.getGenre() == null) {
                        song.setGenre(existing.getGenre());
                    }
                    if (song.getReferenceUrl() == null) {
                        song.setReferenceUrl(existing.getReferenceUrl());
                    }
                    song.setReferenceUrl(UrlValidator.validateAndNormalize(song.getReferenceUrl()));
                    if (song.getRhythm() == null) {
                        song.setRhythm(existing.getRhythm());
                    }

                    if (song.getTags() != null) {
                        if (song.getTags().isEmpty()) {
                            song.setTags(new ArrayList<>());
                        } else {
                            List<Song> library = songRepository.findByUserId(userId);
                            song.setTags(SongTagNormalizer.normalizeForLibrary(song.getTags(), library, id));
                        }
                    }

                    song.setCreated(existing.getCreated());
                    song.setModified(new Date());
                    song.setCreatedBy(existing.getCreatedBy());
                    song.setModifiedBy(normalizedActor != null ? normalizedActor : existing.getModifiedBy());
                    Song saved = songRepository.save(song);
                    log.info("Updated Song [ID={}, Name='{}', User='{}', Actor='{}']", saved.getId(), saved.getTitle(), userId, normalizedActor);
                    return saved;
                });
    }
}
