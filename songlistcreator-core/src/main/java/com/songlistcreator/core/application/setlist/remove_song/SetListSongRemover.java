package com.songlistcreator.core.application.setlist.remove_song;

import com.songlistcreator.core.domain.setlist.SetList;
import com.songlistcreator.core.domain.setlist.SetListRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import java.util.Objects;
import java.util.Optional;

@Slf4j
@RequiredArgsConstructor
public class SetListSongRemover {
    private final SetListRepository setListRepository;

    public Optional<SetList> removeSongFromSetList(Long setListId, Long songId, String userId) {
        return setListRepository.findById(setListId)
                .filter(sl -> Objects.equals(sl.getUserId(), userId))
                .map(setList -> {
                    boolean removed = false;
                    if (setList.getSongs() != null) {
                        removed = setList.getSongs().removeIf(entry -> Objects.equals(entry.getSongId(), songId));
                        if (removed) {
                            log.info("Removed Song [SongID={}] from SetList [SetListID={}, User='{}']", songId, setListId, userId);
                        }
                    }
                    return removed ? setListRepository.save(setList) : setList;
                });
    }
}
