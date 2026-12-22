package com.songlistcreator.core.application.setlist.get_songs;

import com.songlistcreator.core.application.song.arranger.SongArrangerConfigDTO;
import com.songlistcreator.core.application.song.arranger.SongArrangerConfigsProvider;
import com.songlistcreator.core.application.song.get.SongProvider;
import com.songlistcreator.core.domain.setlist.SetListEntry;
import com.songlistcreator.core.domain.setlist.SetListRepository;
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
    private final SongArrangerConfigsProvider arrangerConfigsProvider;
    private final Transposer transposer;

    public List<SetListSongDTO> getSongsInSetList(Long id) {
        return setListRepository.findById(id)
                .map(setList -> {
                    List<SetListSongDTO> result = new ArrayList<>();
                    List<SetListEntry> entries = setList.getSongs();
                    if (entries != null && !entries.isEmpty()) {
                        List<Long> songIds = entries.stream().map(SetListEntry::getSongId).collect(Collectors.toList());
                        Map<Long, Song> songMap = songProvider.getSongs(songIds).stream()
                                .collect(Collectors.toMap(Song::getId, s -> s, (a, b) -> a));

                        List<SongArrangerConfigDTO> resolvedConfigs = arrangerConfigsProvider
                                .resolveForEntries(setList.getKeyboardId(), entries);

                        for (int i = 0; i < entries.size(); i++) {
                            SetListEntry entry = entries.get(i);
                            Song song = songMap.get(entry.getSongId());
                            if (song != null) {
                                String transposed = transposer.transpose(song.getLyrics(), song.getKey(), entry.getTransposition());
                                SongArrangerConfigDTO cfg = i < resolvedConfigs.size() ? resolvedConfigs.get(i) : null;
                                result.add(new SetListSongDTO(song, entry.getTransposition(), transposed, cfg));
                            }
                        }
                    }
                    return result;
                })
                .orElse(new ArrayList<>());
    }
}
