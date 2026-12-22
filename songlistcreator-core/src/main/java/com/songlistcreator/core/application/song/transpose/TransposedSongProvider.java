package com.songlistcreator.core.application.song.transpose;

import com.songlistcreator.core.domain.song.Song;
import com.songlistcreator.core.domain.song.SongRepository;
import com.songlistcreator.core.domain.song.Transposer;
import lombok.RequiredArgsConstructor;
import java.util.ArrayList;
import java.util.Optional;

@RequiredArgsConstructor
public class TransposedSongProvider {
    private final SongRepository songRepository;
    private final Transposer transposer;

    public Optional<Song> getTransposedSong(Long id, int semitones) {
        return songRepository.findById(id)
                .map(song -> {
                    String lyrics = semitones != 0
                            ? transposer.transpose(song.getLyrics(), song.getKey(), semitones)
                            : song.getLyrics();
                    return Song.builder()
                            .id(song.getId())
                            .userId(song.getUserId())
                            .title(song.getTitle())
                            .artist(song.getArtist())
                            .lyrics(lyrics)
                            .genre(song.getGenre())
                            .key(song.getKey())
                            .timeSignature(song.getTimeSignature())
                            .tempo(song.getTempo())
                            .rhythm(song.getRhythm())
                            .referenceUrl(song.getReferenceUrl())
                            .tags(song.getTags() != null ? new ArrayList<>(song.getTags()) : null)
                            .created(song.getCreated())
                            .modified(song.getModified())
                            .createdBy(song.getCreatedBy())
                            .modifiedBy(song.getModifiedBy())
                            .build();
                });
    }
}
