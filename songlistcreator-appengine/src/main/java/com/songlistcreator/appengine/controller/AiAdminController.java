package com.songlistcreator.appengine.controller;

import com.songlistcreator.appengine.ai.AiPromptBuilderService;
import com.songlistcreator.appengine.ai.AiSuggestionApplyService;
import com.songlistcreator.appengine.ai.AiSuggestionDtos.*;
import com.songlistcreator.appengine.security.CurrentUserHelper;
import com.songlistcreator.core.domain.song.SongArrangerConfig;
import com.songlistcreator.core.domain.song.SongArrangerConfigRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Objects;

@RestController
@RequestMapping("/api/admin/ai")
@RequiredArgsConstructor
public class AiAdminController {

    private final AiPromptBuilderService promptBuilderService;
    private final AiSuggestionApplyService applyService;
    private final SongArrangerConfigRepository songArrangerConfigRepository;

    @GetMapping("/song-config-status")
    public ResponseEntity<?> getSongConfigStatus(@RequestParam Long keyboardId) {
        List<Long> songIdsWithConfig = songArrangerConfigRepository.findByKeyboardId(keyboardId).stream()
                .map(SongArrangerConfig::getSongId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        return ResponseEntity.ok(Map.of(
                "keyboardId", keyboardId,
                "songIdsWithConfig", songIdsWithConfig
        ));
    }

    @PostMapping("/prompt")
    public ResponseEntity<?> buildPrompt(@RequestBody PromptRequest request) {
        try {
            return ResponseEntity.ok(promptBuilderService.buildPrompt(request));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/apply/metadata")
    public ResponseEntity<?> applyMetadata(@RequestBody ApplyMetadataRequest request) {
        try {
            String actor = CurrentUserHelper.getCurrentUserEmail();
            return ResponseEntity.ok(applyService.applyMetadata(request, actor));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/apply/tags")
    public ResponseEntity<?> applyTags(@RequestBody ApplyTagsRequest request) {
        try {
            String actor = CurrentUserHelper.getCurrentUserEmail();
            return ResponseEntity.ok(applyService.applyTags(request, actor));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/apply/arranger-configs")
    public ResponseEntity<?> applyArrangerConfigs(@RequestBody ApplyArrangerConfigsRequest request) {
        try {
            return ResponseEntity.ok(applyService.applyArrangerConfigs(request));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}
