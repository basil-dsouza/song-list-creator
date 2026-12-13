package com.songlistcreator.core.application.setlist.update;

import com.songlistcreator.core.domain.setlist.SetList;
import com.songlistcreator.core.domain.setlist.SetListRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import java.util.Optional;

@Slf4j
@RequiredArgsConstructor
public class SetListUpdater {
    private final SetListRepository setListRepository;

    public Optional<SetList> updateSetList(Long id, SetList updated, String userId) {
        return setListRepository.findById(id)
                .filter(sl -> sl.getUserId().equals(userId))
                .map(existing -> {
                    existing.setName(updated.getName());
                    existing.setKeyboardId(updated.getKeyboardId());
                    if (updated.getSongs() != null) {
                        existing.setSongs(updated.getSongs());
                    }
                    SetList saved = setListRepository.save(existing);
                    log.info("Updated SetList [ID={}, Name='{}', User='{}']", saved.getId(), saved.getName(), userId);
                    return saved;
                });
    }
}
