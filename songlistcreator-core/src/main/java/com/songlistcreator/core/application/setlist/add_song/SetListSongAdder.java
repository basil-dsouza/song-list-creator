package com.songlistcreator.core.application.setlist.add_song;

import com.songlistcreator.core.domain.setlist.SetList;
import com.songlistcreator.core.domain.setlist.SetListEntry;
import com.songlistcreator.core.domain.setlist.SetListRepository;
import com.songlistcreator.core.application.song.get.SongProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import java.util.ArrayList;
import java.util.Objects;
import java.util.Optional;

@Slf4j
@RequiredArgsConstructor
public class SetListSongAdder {
    private final SetListRepository setListRepository;
    private final SongProvider songProvider;

    public Optional<SetList> addSongToSetList(Long setListId, Long songId, String userId) {
        return addSongToSetList(setListId, songId, null, userId);
    }

    public Optional<SetList> addSongToSetList(Long setListId, Long songId, Long arrangerConfigId, String userId) {
        return setListRepository.findById(setListId)
                .filter(sl -> Objects.equals(sl.getUserId(), userId))
                .map(setList -> {
                    boolean changed = false;
                    if (songProvider.getSong(songId).isPresent()) {
                        if (setList.getSongs() == null) {
                            setList.setSongs(new ArrayList<>());
                        }
                        boolean exists = setList.getSongs().stream()
                                .anyMatch(entry -> Objects.equals(entry.getSongId(), songId));

                        if (!exists) {
                            setList.getSongs().add(new SetListEntry(songId, 0, arrangerConfigId));
                            changed = true;
                            log.info("Added Song [SongID={}] to SetList [SetListID={}, User='{}', ArrangerConfigID={}]",
                                    songId, setListId, userId, arrangerConfigId);
                        }
                    }
                    return changed ? setListRepository.save(setList) : setList;
                });
    }
}
