package com.songlistcreator.core.application.setlist.get_songs;

import com.songlistcreator.core.application.song.arranger.SongArrangerConfigDTO;
import com.songlistcreator.core.domain.song.Song;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class SetListSongDTO {
    private Song song;
    private int transposition;
    private String transposedLyrics;
    private SongArrangerConfigDTO arrangerConfig;

    public SetListSongDTO(Song song, int transposition, String transposedLyrics) {
        this(song, transposition, transposedLyrics, null);
    }
}
