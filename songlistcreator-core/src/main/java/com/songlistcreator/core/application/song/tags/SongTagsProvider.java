package com.songlistcreator.core.application.song.tags;

import com.songlistcreator.core.domain.song.Song;
import com.songlistcreator.core.domain.song.SongRepository;
import lombok.RequiredArgsConstructor;

import java.util.*;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public class SongTagsProvider {
    private final SongRepository songRepository;

    public List<TagSummaryDTO> listTags(String userId) {
        List<Song> songs = songRepository.findByUserId(userId);
        Map<String, Integer> counts = new HashMap<>();

        for (Song song : songs) {
            if (song.getTags() == null) {
                continue;
            }
            Set<String> distinctInSong = new LinkedHashSet<>();
            for (String tag : song.getTags()) {
                String norm = SongTagNormalizer.normalizeSingle(tag);
                if (norm != null) {
                    distinctInSong.add(norm);
                }
            }
            for (String tag : distinctInSong) {
                counts.merge(tag, 1, Integer::sum);
            }
        }

        return counts.entrySet().stream()
                .map(e -> new TagSummaryDTO(e.getKey(), e.getValue()))
                .sorted(Comparator
                        .comparing(TagSummaryDTO::getName, String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(TagSummaryDTO::getName))
                .collect(Collectors.toList());
    }
}
