package com.songlistcreator.appengine.repository;

import com.google.cloud.spring.data.datastore.repository.DatastoreRepository;
import com.songlistcreator.appengine.domain.KeyboardStyleRecord;

import java.util.List;

public interface KeyboardStyleRecordRepository extends DatastoreRepository<KeyboardStyleRecord, Long> {
    List<KeyboardStyleRecord> findByKeyboardId(Long keyboardId);
}
