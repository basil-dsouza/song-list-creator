package com.songlistcreator.core.application.song.list;

import com.songlistcreator.core.domain.song.Song;
import com.songlistcreator.core.domain.song.SongRepository;
import lombok.RequiredArgsConstructor;
import java.util.List;

@RequiredArgsConstructor
public class SongsProvider {
    private final SongRepository songRepository;

    public List<Song> listSongs(String userId) {
        return songRepository.findByUserId(userId);
    }
}
