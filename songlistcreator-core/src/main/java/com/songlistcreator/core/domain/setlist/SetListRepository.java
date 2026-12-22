package com.songlistcreator.core.domain.setlist;

import com.songlistcreator.core.domain.setlist.SetList;
import java.util.List;
import java.util.Optional;

public interface SetListRepository {
    SetList save(SetList setList);

    List<SetList> saveAll(List<SetList> setLists);

    Optional<SetList> findById(Long id);

    void deleteById(Long id);

    List<SetList> findByUserId(String userId);

    List<SetList> findAll();
}
