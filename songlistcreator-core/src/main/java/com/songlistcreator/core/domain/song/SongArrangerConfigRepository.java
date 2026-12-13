package com.songlistcreator.core.domain.song;

import java.util.List;
import java.util.Optional;

public interface SongArrangerConfigRepository {
    SongArrangerConfig save(SongArrangerConfig config);

    List<SongArrangerConfig> saveAll(List<SongArrangerConfig> configs);

    Optional<SongArrangerConfig> findById(Long id);

    List<SongArrangerConfig> findByIds(List<Long> ids);

    List<SongArrangerConfig> findBySongId(Long songId);

    List<SongArrangerConfig> findBySongIds(List<Long> songIds);

    List<SongArrangerConfig> findByKeyboardId(Long keyboardId);

    long countByKeyboardId(Long keyboardId);

    void deleteById(Long id);

    void deleteBySongId(Long songId);

    void deleteByKeyboardId(Long keyboardId);
}
