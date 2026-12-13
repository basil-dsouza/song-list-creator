package com.songlistcreator.appengine.repository;

import com.google.cloud.spring.data.datastore.repository.DatastoreRepository;
import com.songlistcreator.appengine.domain.SongArrangerConfigRecord;

import java.util.List;

public interface SongArrangerConfigRecordRepository extends DatastoreRepository<SongArrangerConfigRecord, Long> {
    List<SongArrangerConfigRecord> findBySongId(Long songId);

    List<SongArrangerConfigRecord> findByKeyboardId(Long keyboardId);
}
