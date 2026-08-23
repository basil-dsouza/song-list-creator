package com.songlistcreator.core.application.setlist.list;

import com.songlistcreator.core.domain.setlist.SetList;
import com.songlistcreator.core.domain.setlist.SetListRepository;
import lombok.RequiredArgsConstructor;
import java.util.List;

@RequiredArgsConstructor
public class SetListsProvider {
    private final SetListRepository setListRepository;

    public List<SetList> listSetLists(String userId) {
        return setListRepository.findByUserId(userId);
    }
}
