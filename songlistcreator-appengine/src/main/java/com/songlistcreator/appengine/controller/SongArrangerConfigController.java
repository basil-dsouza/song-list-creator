package com.songlistcreator.appengine.controller;

import com.songlistcreator.core.application.song.arranger.SongArrangerConfigCreator;
import com.songlistcreator.core.application.song.arranger.SongArrangerConfigDTO;
import com.songlistcreator.core.application.song.arranger.SongArrangerConfigDeleter;
import com.songlistcreator.core.application.song.arranger.SongArrangerConfigUpdater;
import com.songlistcreator.core.application.song.arranger.SongArrangerConfigsProvider;
import com.songlistcreator.core.domain.setlist.SetListEntry;
import com.songlistcreator.core.domain.song.SongArrangerConfig;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class SongArrangerConfigController {

    private final SongArrangerConfigCreator configCreator;
    private final SongArrangerConfigUpdater configUpdater;
    private final SongArrangerConfigDeleter configDeleter;
    private final SongArrangerConfigsProvider configsProvider;

    @GetMapping("/api/songs/{songId}/arranger-configs")
    public List<SongArrangerConfigDTO> getConfigsForSong(@PathVariable Long songId) {
        return configsProvider.getConfigsForSong(songId);
    }

    @PostMapping("/api/songs/{songId}/arranger-configs")
    public ResponseEntity<?> createConfig(@PathVariable Long songId, @RequestBody SongArrangerConfig config) {
        try {
            SongArrangerConfig saved = configCreator.createConfig(songId, config);
            return configsProvider.getConfig(saved.getId())
                    .<ResponseEntity<?>>map(ResponseEntity::ok)
                    .orElse(ResponseEntity.ok(saved));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/api/songs/{songId}/arranger-configs/{configId}")
    public ResponseEntity<?> updateConfig(
            @PathVariable Long songId,
            @PathVariable Long configId,
            @RequestBody SongArrangerConfig config) {
        try {
            return configUpdater.updateConfig(songId, configId, config)
                    .<ResponseEntity<?>>map(saved -> configsProvider.getConfig(saved.getId())
                            .<ResponseEntity<?>>map(ResponseEntity::ok)
                            .orElse(ResponseEntity.ok(saved)))
                    .orElse(ResponseEntity.notFound().build());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @DeleteMapping("/api/songs/{songId}/arranger-configs/{configId}")
    public ResponseEntity<Void> deleteConfig(@PathVariable Long songId, @PathVariable Long configId) {
        return configDeleter.deleteConfig(songId, configId)
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }

    @PostMapping("/api/arranger-configs/resolve")
    public List<SongArrangerConfigDTO> resolveForSetList(@RequestBody ResolveSetListConfigsRequest request) {
        if (request == null || request.getEntries() == null) {
            return List.of();
        }
        return configsProvider.resolveForEntries(request.getKeyboardId(), request.getEntries());
    }

    @Data
    public static class ResolveSetListConfigsRequest {
        private Long keyboardId;
        private List<SetListEntry> entries;
    }
}
