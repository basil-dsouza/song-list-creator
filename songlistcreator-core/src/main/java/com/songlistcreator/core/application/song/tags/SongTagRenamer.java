package com.songlistcreator.core.application.song.tags;

import com.songlistcreator.core.application.user.EmailNormalizer;
import com.songlistcreator.core.domain.song.Song;
import com.songlistcreator.core.domain.song.SongRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.*;

@Slf4j
@RequiredArgsConstructor
public class SongTagRenamer {
    private final SongRepository songRepository;

    public int renameTag(String userId, String oldTag, String newTag) {
        return renameTag(userId, oldTag, newTag, null);
    }

    public int renameTag(String userId, String oldTag, String newTag, String actorEmail) {
        String normalizedOld = SongTagNormalizer.normalizeSingle(oldTag);
        String normalizedNew = SongTagNormalizer.normalizeSingle(newTag);
        if (normalizedOld == null || normalizedNew == null) {
            throw new IllegalArgumentException("Both oldTag and newTag must be non-empty.");
        }
        if (normalizedOld.equals(normalizedNew)) {
            return 0;
        }

        String normalizedActor = EmailNormalizer.normalize(actorEmail);
        List<Song> songs = songRepository.findByUserId(userId);
        List<Song> modifiedSongs = new ArrayList<>();
        Date now = new Date();

        for (Song song : songs) {
            if (song.getTags() == null || song.getTags().isEmpty()) {
                continue;
            }

            boolean matched = false;
            List<String> updatedTags = new ArrayList<>();
            for (String raw : song.getTags()) {
                String norm = SongTagNormalizer.normalizeSingle(raw);
                if (norm == null) {
                    continue;
                }
                if (norm.equalsIgnoreCase(normalizedOld)) {
                    updatedTags.add(normalizedNew);
                    matched = true;
                } else {
                    updatedTags.add(norm);
                }
            }

            if (matched) {
                song.setTags(SongTagNormalizer.deduplicatePreservingOrder(updatedTags));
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
        log.info("Renamed tag '{}' -> '{}' across {} song(s) [User='{}', Actor='{}']",
                normalizedOld, normalizedNew, updatedCount, userId, normalizedActor);
        return updatedCount;
    }
}
