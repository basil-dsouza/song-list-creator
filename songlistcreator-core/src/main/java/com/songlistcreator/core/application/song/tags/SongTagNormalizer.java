package com.songlistcreator.core.application.song.tags;

import com.songlistcreator.core.domain.song.Song;

import java.util.*;

public final class SongTagNormalizer {

    private SongTagNormalizer() {
    }

    public static String normalizeSingle(String raw) {
        if (raw == null) {
            return null;
        }
        String collapsed = raw.trim().replaceAll("\\s+", " ");
        return collapsed.isEmpty() ? null : collapsed;
    }

    public static List<String> normalizeForLibrary(List<String> rawTags, List<Song> librarySongs, Long excludeSongId) {
        if (rawTags == null || rawTags.isEmpty()) {
            return new ArrayList<>();
        }

        Map<String, String> canonicalByLower = new HashMap<>();
        if (librarySongs != null) {
            for (Song s : librarySongs) {
                if (excludeSongId != null && excludeSongId.equals(s.getId())) {
                    continue;
                }
                if (s.getTags() != null) {
                    for (String existingTag : s.getTags()) {
                        String norm = normalizeSingle(existingTag);
                        if (norm != null) {
                            canonicalByLower.putIfAbsent(norm.toLowerCase(), norm);
                        }
                    }
                }
            }
        }

        List<String> result = new ArrayList<>();
        Set<String> seenLower = new HashSet<>();
        for (String raw : rawTags) {
            String norm = normalizeSingle(raw);
            if (norm == null) {
                continue;
            }
            String lower = norm.toLowerCase();
            if (!seenLower.add(lower)) {
                continue;
            }
            String canonical = canonicalByLower.getOrDefault(lower, norm);
            result.add(canonical);
        }
        return result;
    }

    public static List<String> deduplicatePreservingOrder(List<String> tags) {
        if (tags == null || tags.isEmpty()) {
            return new ArrayList<>();
        }
        List<String> result = new ArrayList<>();
        Set<String> seenLower = new HashSet<>();
        for (String raw : tags) {
            String norm = normalizeSingle(raw);
            if (norm != null && seenLower.add(norm.toLowerCase())) {
                result.add(norm);
            }
        }
        return result;
    }

    public static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
