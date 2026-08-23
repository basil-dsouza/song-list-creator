package com.songlistcreator.core.application.setlist.get_songs;

import com.songlistcreator.core.domain.setlist.SetListEntry;
import com.songlistcreator.core.domain.setlist.SetListRepository;
import com.songlistcreator.core.application.song.get.SongProvider;
import com.songlistcreator.core.domain.song.Song;
import com.songlistcreator.core.domain.song.Transposer;
import lombok.RequiredArgsConstructor;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public class SetListSongsProvider {
    private final SetListRepository setListRepository;
    private final SongProvider songProvider;

    public List<SetListSongDTO> getSongsInSetList(Long id) {
        Transposer transposer = new Transposer();
        return setListRepository.findById(id)
                .map(setList -> {
                    List<SetListSongDTO> result = new ArrayList<>();
                    if (setList.getSongs() != null && !setList.getSongs().isEmpty()) {
                        List<Long> songIds = setList.getSongs().stream().map(SetListEntry::getSongId).collect(Collectors.toList());
                        Map<Long, Song> songMap = songProvider.getSongs(songIds).stream()
                                .collect(Collectors.toMap(Song::getId, s -> s));

                        for (SetListEntry entry : setList.getSongs()) {
                            Song song = songMap.get(entry.getSongId());
                            if (song != null) {
                                String transposed = transposer.transpose(song.getLyrics(), song.getKey(), entry.getTransposition());
                                result.add(new SetListSongDTO(song, entry.getTransposition(), transposed));
                            }
                        }
                    }
                    return result;
                })
                .orElse(new ArrayList<>());
    }
}
