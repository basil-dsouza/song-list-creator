package com.songlistcreator.core.application.setlist.create;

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
        setList.setUserId(userId);
        if (setList.getSongs() == null) {
            setList.setSongs(new ArrayList<>());
        }
        SetList saved = setListRepository.save(setList);
        log.info("Created SetList [ID={}, Name='{}', User='{}']", saved.getId(), saved.getName(), userId);
        return saved;
    }
}
