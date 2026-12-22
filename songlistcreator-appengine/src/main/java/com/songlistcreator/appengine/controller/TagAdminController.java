package com.songlistcreator.appengine.controller;

import com.songlistcreator.appengine.security.CurrentUserHelper;
import com.songlistcreator.core.application.song.tags.SongTagDeleter;
import com.songlistcreator.core.application.song.tags.SongTagRenamer;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/tags")
@RequiredArgsConstructor
public class TagAdminController {

    private static final String DEFAULT_USER_ID = "default-user";

    private final SongTagRenamer songTagRenamer;
    private final SongTagDeleter songTagDeleter;

    @PutMapping("/rename")
    public ResponseEntity<?> renameTag(@RequestBody(required = false) RenameTagRequest request) {
        if (request == null || request.getOldTag() == null || request.getNewTag() == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Both oldTag and newTag are required."));
        }
        String actor = CurrentUserHelper.getCurrentUserEmail();
        int updated = songTagRenamer.renameTag(DEFAULT_USER_ID, request.getOldTag(), request.getNewTag(), actor);
        return ResponseEntity.ok(Map.of(
                "oldTag", request.getOldTag(),
                "newTag", request.getNewTag(),
                "updatedSongs", updated
        ));
    }

    @DeleteMapping
    public ResponseEntity<?> deleteTag(@RequestParam String tag) {
        String actor = CurrentUserHelper.getCurrentUserEmail();
        int updated = songTagDeleter.deleteTag(DEFAULT_USER_ID, tag, actor);
        return ResponseEntity.ok(Map.of(
                "tag", tag,
                "updatedSongs", updated
        ));
    }

    @Data
    public static class RenameTagRequest {
        private String oldTag;
        private String newTag;
    }
}
