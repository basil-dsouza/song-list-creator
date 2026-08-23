package com.songlistcreator.core.application.setlist.get;

import com.songlistcreator.core.domain.setlist.SetList;
import com.songlistcreator.core.domain.setlist.SetListRepository;
import lombok.RequiredArgsConstructor;
import java.util.Optional;

@RequiredArgsConstructor
public class SetListProvider {
    private final SetListRepository setListRepository;

    public Optional<SetList> getSetList(Long id) {
        return setListRepository.findById(id);
    }
}
