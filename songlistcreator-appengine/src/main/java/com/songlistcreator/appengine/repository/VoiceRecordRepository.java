package com.songlistcreator.appengine.repository;

import com.google.cloud.spring.data.datastore.repository.DatastoreRepository;
import com.songlistcreator.appengine.domain.VoiceRecord;

import java.util.List;

public interface VoiceRecordRepository extends DatastoreRepository<VoiceRecord, Long> {
    List<VoiceRecord> findByKeyboardId(Long keyboardId);
}
