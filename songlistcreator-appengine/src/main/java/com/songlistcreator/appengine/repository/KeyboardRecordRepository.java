package com.songlistcreator.appengine.repository;

import com.google.cloud.spring.data.datastore.repository.DatastoreRepository;
import com.songlistcreator.appengine.domain.KeyboardRecord;

public interface KeyboardRecordRepository extends DatastoreRepository<KeyboardRecord, Long> {
}
