package com.songlistcreator.core.application.setlist.delete;

import com.songlistcreator.core.domain.setlist.SetListRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
public class SetListDeleter {
    private final SetListRepository setListRepository;

    public void deleteSetList(Long id) {
        setListRepository.deleteById(id);
        log.info("Deleted SetList [ID={}]", id);
    }
}
