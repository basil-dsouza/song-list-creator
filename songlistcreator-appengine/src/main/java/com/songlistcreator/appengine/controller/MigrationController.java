package com.songlistcreator.appengine.controller;

import com.google.cloud.datastore.Datastore;
import com.google.cloud.datastore.DatastoreOptions;
import com.google.cloud.datastore.Entity;
import com.google.cloud.datastore.Query;
import com.google.cloud.datastore.QueryResults;
import com.songlistcreator.core.application.song.create.SongCreator;
import com.songlistcreator.core.application.song.format.ChordProConverter;
import com.songlistcreator.core.domain.song.Song;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/migration")
@Profile("migration")
@RequiredArgsConstructor
public class MigrationController {

    private static final Logger log = LoggerFactory.getLogger(MigrationController.class);

    private final SongCreator songCreator;
    private final ChordProConverter chordProConverter;
    
    private static final String DEFAULT_USER_ID = "default-user";

    @PostMapping("/run-songs")
    public ResponseEntity<Map<String, Object>> runMigration() {
        log.info("Starting Datastore Migration for old songs...");
        
        // We create a fresh Datastore instance without a namespace to query the old data.
        Datastore defaultDatastore = DatastoreOptions.getDefaultInstance().getService();

        Query<Entity> query = Query.newEntityQueryBuilder()
                .setKind("Song")
                .build();

        QueryResults<Entity> results = defaultDatastore.run(query);
        int count = 0;
        int errors = 0;

        while (results.hasNext()) {
            Entity oldSong = results.next();
            try {
                Song newSong = new Song();
                
                if (oldSong.contains("title")) {
                    newSong.setTitle(oldSong.getString("title"));
                } else {
                    newSong.setTitle("Untitled Song");
                }
                
                newSong.setArtist("Unknown");
                
                if (oldSong.contains("key")) {
                    newSong.setKey(oldSong.getString("key"));
                }
                
                if (oldSong.contains("lyrics")) {
                    String oldLyrics = oldSong.getString("lyrics");
                    String convertedLyrics = chordProConverter.convertToChordPro(oldLyrics);
                    newSong.setLyrics(convertedLyrics);
                }

                // Map old metadata to tags
                List<String> tags = new ArrayList<>();
                if (oldSong.contains("timing") && !oldSong.getString("timing").isEmpty()) {
                    tags.add(oldSong.getString("timing"));
                }
                if (oldSong.contains("type") && !oldSong.getString("type").isEmpty()) {
                    tags.add(oldSong.getString("type"));
                }
                if (oldSong.contains("rhythm") && !oldSong.getString("rhythm").isEmpty()) {
                    tags.add(oldSong.getString("rhythm"));
                }
                newSong.setTags(tags);

                // Save using the existing use case which saves to the 'songlistcreator' namespace
                songCreator.createSong(newSong, DEFAULT_USER_ID);
                count++;
                
            } catch (Exception e) {
                log.error("Failed to migrate song entity: {}", oldSong.getKey(), e);
                errors++;
            }
        }

        log.info("Migration completed. Migrated {} songs. Errors: {}", count, errors);
        return ResponseEntity.ok(Map.of(
                "status", "success",
                "migrated", count,
                "errors", errors
        ));
    }
}
