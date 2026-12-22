package com.songlistcreator.core.application.setlist.update;

import com.songlistcreator.core.application.user.EmailNormalizer;
import com.songlistcreator.core.domain.setlist.SetList;
import com.songlistcreator.core.domain.setlist.SetListRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import java.util.Objects;
import java.util.Optional;

@Slf4j
@RequiredArgsConstructor
public class SetListUpdater {
    private final SetListRepository setListRepository;

    public Optional<SetList> updateSetList(Long id, SetList updated, String userId) {
        return updateSetList(id, updated, userId, null);
    }

    public Optional<SetList> updateSetList(Long id, SetList updated, String userId, String actorEmail) {
        String normalizedActor = EmailNormalizer.normalize(actorEmail);
        return setListRepository.findById(id)
                .filter(sl -> Objects.equals(sl.getUserId(), userId))
                .map(existing -> {
                    existing.setName(updated.getName());
                    existing.setKeyboardId(updated.getKeyboardId());
                    if (updated.getSongs() != null) {
                        existing.setSongs(updated.getSongs());
                    }
                    if (normalizedActor != null) {
                        existing.setModifiedBy(normalizedActor);
                    }
                    SetList saved = setListRepository.save(existing);
                    log.info("Updated SetList [ID={}, Name='{}', User='{}', Actor='{}']", saved.getId(), saved.getName(), userId, normalizedActor);
                    return saved;
                });
    }
}
