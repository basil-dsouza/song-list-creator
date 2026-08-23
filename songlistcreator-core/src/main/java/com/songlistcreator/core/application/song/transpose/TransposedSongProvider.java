package com.songlistcreator.core.application.song.transpose;

import com.songlistcreator.core.domain.song.Song;
import com.songlistcreator.core.domain.song.SongRepository;
import com.songlistcreator.core.domain.song.Transposer;
import lombok.RequiredArgsConstructor;
import java.util.Optional;

@RequiredArgsConstructor
public class TransposedSongProvider {
    private final SongRepository songRepository;
    private final Transposer transposer;

    public Optional<Song> getTransposedSong(Long id, int semitones) {
        return songRepository.findById(id)
                .map(song -> {
                    if (semitones != 0) {
                        String transposed = transposer.transpose(song.getLyrics(), song.getKey(), semitones);
                        song.setLyrics(transposed);
                    }
                    return song;
                });
    }
}
