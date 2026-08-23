package com.songlistcreator.core.application.song.search;

import com.songlistcreator.core.domain.song.Song;
import com.songlistcreator.core.domain.song.SongRepository;
import lombok.RequiredArgsConstructor;
import java.util.List;

@RequiredArgsConstructor
public class SongSearcher {
    private final SongRepository songRepository;

    public List<Song> searchSongs(String userId, String title) {
        return songRepository.findByUserIdAndTitle(userId, title);
    }
}
