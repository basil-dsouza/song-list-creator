package com.songlistcreator.core.application.setlist.create;

import com.songlistcreator.core.application.user.EmailNormalizer;
import com.songlistcreator.core.domain.setlist.SetList;
import com.songlistcreator.core.domain.setlist.SetListRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import java.util.ArrayList;

@Slf4j
@RequiredArgsConstructor
public class SetListCreator {
    private final SetListRepository setListRepository;

    public SetList createSetList(SetList setList, String userId) {
        return createSetList(setList, userId, null);
    }

    public SetList createSetList(SetList setList, String userId, String actorEmail) {
        setList.setId(null);
        setList.setUserId(userId);
        if (setList.getSongs() == null) {
            setList.setSongs(new ArrayList<>());
        }
        String normalizedActor = EmailNormalizer.normalize(actorEmail);
        if (normalizedActor != null) {
            setList.setCreatedBy(normalizedActor);
            setList.setModifiedBy(normalizedActor);
        }
        SetList saved = setListRepository.save(setList);
        log.info("Created SetList [ID={}, Name='{}', User='{}', Actor='{}']", saved.getId(), saved.getName(), userId, normalizedActor);
        return saved;
    }
}
