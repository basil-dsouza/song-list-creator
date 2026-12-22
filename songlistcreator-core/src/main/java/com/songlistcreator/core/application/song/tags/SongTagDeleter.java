package com.songlistcreator.core.application.song.tags;

import com.songlistcreator.core.application.user.EmailNormalizer;
import com.songlistcreator.core.domain.song.Song;
import com.songlistcreator.core.domain.song.SongRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Slf4j
@RequiredArgsConstructor
public class SongTagDeleter {
    private final SongRepository songRepository;

    public int deleteTag(String userId, String tag) {
        return deleteTag(userId, tag, null);
    }

    public int deleteTag(String userId, String tag, String actorEmail) {
        String normalizedTarget = SongTagNormalizer.normalizeSingle(tag);
        if (normalizedTarget == null) {
            throw new IllegalArgumentException("Tag must be non-empty.");
        }

        String normalizedActor = EmailNormalizer.normalize(actorEmail);
        List<Song> songs = songRepository.findByUserId(userId);
        List<Song> modifiedSongs = new ArrayList<>();
        Date now = new Date();

        for (Song song : songs) {
            if (song.getTags() == null || song.getTags().isEmpty()) {
                continue;
            }

            boolean removed = false;
            List<String> remaining = new ArrayList<>();
            for (String raw : song.getTags()) {
                String norm = SongTagNormalizer.normalizeSingle(raw);
                if (norm == null) {
                    continue;
                }
                if (norm.equalsIgnoreCase(normalizedTarget)) {
                    removed = true;
                } else {
                    remaining.add(norm);
                }
            }

            if (removed) {
                song.setTags(SongTagNormalizer.deduplicatePreservingOrder(remaining));
                song.setModified(now);
                if (normalizedActor != null) {
                    song.setModifiedBy(normalizedActor);
                }
                modifiedSongs.add(song);
            }
        }

        if (!modifiedSongs.isEmpty()) {
            songRepository.saveAll(modifiedSongs);
        }

        int updatedCount = modifiedSongs.size();
        log.info("Deleted tag '{}' across {} song(s) [User='{}', Actor='{}']",
                normalizedTarget, updatedCount, userId, normalizedActor);
        return updatedCount;
    }
}
