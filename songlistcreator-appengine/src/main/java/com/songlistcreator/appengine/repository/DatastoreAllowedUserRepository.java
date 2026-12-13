package com.songlistcreator.appengine.repository;

import com.google.cloud.spring.data.datastore.repository.DatastoreRepository;
import com.songlistcreator.appengine.domain.AllowedUserRecord;
import org.springframework.context.annotation.Profile;

@Profile("!local")
public interface DatastoreAllowedUserRepository extends DatastoreRepository<AllowedUserRecord, String> {
}
