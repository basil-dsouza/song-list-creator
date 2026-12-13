package com.songlistcreator.appengine.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.songlistcreator.core.application.arranger.catalog.ArrangerCatalogExporter;
import com.songlistcreator.core.application.arranger.catalog.ArrangerCatalogImporter;
import com.songlistcreator.core.application.arranger.catalog.ArrangerCatalogPayload;
import com.songlistcreator.core.application.arranger.catalog.ArrangerImportPreview;
import com.songlistcreator.core.application.arranger.keyboard.create.KeyboardCreator;
import com.songlistcreator.core.application.arranger.keyboard.delete.KeyboardDeleter;
import com.songlistcreator.core.application.arranger.keyboard.get.KeyboardProvider;
import com.songlistcreator.core.application.arranger.keyboard.update.KeyboardUpdater;
import com.songlistcreator.core.application.arranger.style.create.KeyboardStyleCreator;
import com.songlistcreator.core.application.arranger.style.delete.KeyboardStyleDeleter;
import com.songlistcreator.core.application.arranger.style.update.KeyboardStyleUpdater;
import com.songlistcreator.core.application.arranger.voice.create.VoiceCreator;
import com.songlistcreator.core.application.arranger.voice.delete.VoiceDeleter;
import com.songlistcreator.core.application.arranger.voice.update.VoiceUpdater;
import com.songlistcreator.core.domain.arranger.Keyboard;
import com.songlistcreator.core.domain.arranger.KeyboardStyle;
import com.songlistcreator.core.domain.arranger.KeyboardStyleRepository;
import com.songlistcreator.core.domain.arranger.Voice;
import com.songlistcreator.core.domain.arranger.VoiceRepository;
import com.songlistcreator.core.domain.song.SongArrangerConfigRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/keyboards")
@RequiredArgsConstructor
public class ArrangerAdminController {

    private final KeyboardCreator keyboardCreator;
    private final KeyboardUpdater keyboardUpdater;
    private final KeyboardProvider keyboardProvider;
    private final KeyboardDeleter keyboardDeleter;
    private final KeyboardStyleCreator styleCreator;
    private final KeyboardStyleUpdater styleUpdater;
    private final KeyboardStyleDeleter styleDeleter;
    private final VoiceCreator voiceCreator;
    private final VoiceUpdater voiceUpdater;
    private final VoiceDeleter voiceDeleter;
    private final ArrangerCatalogImporter catalogImporter;
    private final ArrangerCatalogExporter catalogExporter;
    private final KeyboardStyleRepository styleRepository;
    private final VoiceRepository voiceRepository;
    private final SongArrangerConfigRepository songArrangerConfigRepository;
    private final ObjectMapper objectMapper;

    @PostMapping
    public ResponseEntity<?> createKeyboard(@RequestBody Keyboard keyboard) {
        try {
            return ResponseEntity.ok(keyboardCreator.createKeyboard(keyboard));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateKeyboard(@PathVariable Long id, @RequestBody Keyboard keyboard) {
        try {
            return keyboardUpdater.updateKeyboard(id, keyboard)
                    .map(ResponseEntity::ok)
                    .orElse(ResponseEntity.notFound().build());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/{id}/usage")
    public ResponseEntity<Map<String, Object>> getKeyboardUsage(@PathVariable Long id) {
        if (keyboardProvider.getKeyboard(id).isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(Map.of(
                "keyboardId", id,
                "styleCount", styleRepository.findByKeyboardId(id).size(),
                "voiceCount", voiceRepository.findByKeyboardId(id).size(),
                "songConfigCount", songArrangerConfigRepository.countByKeyboardId(id)
        ));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteKeyboard(@PathVariable Long id) {
        if (keyboardProvider.getKeyboard(id).isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        keyboardDeleter.deleteKeyboard(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/styles")
    public ResponseEntity<?> createStyle(@PathVariable Long id, @RequestBody KeyboardStyle style) {
        try {
            return ResponseEntity.ok(styleCreator.createStyle(id, style));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/{id}/styles/{styleId}")
    public ResponseEntity<?> updateStyle(
            @PathVariable Long id,
            @PathVariable Long styleId,
            @RequestBody KeyboardStyle style) {
        try {
            return styleUpdater.updateStyle(id, styleId, style)
                    .map(ResponseEntity::ok)
                    .orElse(ResponseEntity.notFound().build());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @DeleteMapping("/{id}/styles/{styleId}")
    public ResponseEntity<Void> deleteStyle(@PathVariable Long id, @PathVariable Long styleId) {
        return styleDeleter.deleteStyle(id, styleId)
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }

    @PostMapping("/{id}/voices")
    public ResponseEntity<?> createVoice(@PathVariable Long id, @RequestBody Voice voice) {
        try {
            return ResponseEntity.ok(voiceCreator.createVoice(id, voice));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/{id}/voices/{voiceId}")
    public ResponseEntity<?> updateVoice(
            @PathVariable Long id,
            @PathVariable Long voiceId,
            @RequestBody Voice voice) {
        try {
            return voiceUpdater.updateVoice(id, voiceId, voice)
                    .map(ResponseEntity::ok)
                    .orElse(ResponseEntity.notFound().build());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @DeleteMapping("/{id}/voices/{voiceId}")
    public ResponseEntity<Void> deleteVoice(@PathVariable Long id, @PathVariable Long voiceId) {
        return voiceDeleter.deleteVoice(id, voiceId)
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }

    @PostMapping("/import/preview")
    public ArrangerImportPreview previewImport(@RequestBody ArrangerCatalogPayload payload) {
        return catalogImporter.preview(payload);
    }

    @PostMapping("/import")
    public ResponseEntity<ArrangerImportPreview> commitImport(@RequestBody ArrangerCatalogPayload payload) {
        ArrangerImportPreview result = catalogImporter.commit(payload);
        if (!result.isValid()) {
            return ResponseEntity.badRequest().body(result);
        }
        return ResponseEntity.ok(result);
    }

    @GetMapping("/{id}/export")
    public ResponseEntity<byte[]> exportCatalog(@PathVariable Long id) {
        return catalogExporter.exportCatalog(id)
                .map(payload -> {
                    try {
                        ObjectMapper prettyMapper = objectMapper.copy()
                                .enable(SerializationFeature.INDENT_OUTPUT);
                        byte[] jsonBytes = prettyMapper.writeValueAsString(payload)
                                .getBytes(StandardCharsets.UTF_8);
                        String modelSlug = payload.getKeyboard().getModel()
                                .trim()
                                .replaceAll("[^a-zA-Z0-9._-]+", "-")
                                .toLowerCase();
                        String filename = modelSlug + "-catalog-" + LocalDate.now() + ".json";
                        return ResponseEntity.ok()
                                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                                .contentType(new MediaType(MediaType.APPLICATION_JSON, StandardCharsets.UTF_8))
                                .body(jsonBytes);
                    } catch (Exception e) {
                        throw new RuntimeException("Failed to serialize arranger catalog", e);
                    }
                })
                .orElse(ResponseEntity.notFound().build());
    }
}
