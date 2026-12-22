package com.songlistcreator.appengine.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.songlistcreator.core.application.arranger.catalog.ArrangerCatalogImporter;
import com.songlistcreator.core.application.arranger.catalog.ArrangerCatalogPayload;
import com.songlistcreator.core.application.arranger.catalog.ArrangerImportPreview;
import com.songlistcreator.core.application.song.arranger.SongArrangerConfigCreator;
import com.songlistcreator.core.domain.arranger.Keyboard;
import com.songlistcreator.core.domain.arranger.KeyboardRepository;
import com.songlistcreator.core.domain.arranger.KeyboardStyle;
import com.songlistcreator.core.domain.arranger.KeyboardStyleRepository;
import com.songlistcreator.core.domain.arranger.Voice;
import com.songlistcreator.core.domain.arranger.VoiceRepository;
import com.songlistcreator.core.domain.song.ConfigVoice;
import com.songlistcreator.core.domain.song.Song;
import com.songlistcreator.core.domain.song.SongArrangerConfig;
import com.songlistcreator.core.domain.song.SongArrangerConfigRepository;
import com.songlistcreator.core.domain.song.SongRepository;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.InputStream;
import java.util.*;

@Slf4j
@RestController
@RequestMapping("/api/admin/dev")
@Profile("local")
@RequiredArgsConstructor
public class ArrangerDevSeedController {

    private static final String DEFAULT_USER_ID = "default-user";

    private final ArrangerCatalogImporter catalogImporter;
    private final SongRepository songRepository;
    private final KeyboardRepository keyboardRepository;
    private final KeyboardStyleRepository styleRepository;
    private final VoiceRepository voiceRepository;
    private final SongArrangerConfigRepository configRepository;
    private final SongArrangerConfigCreator configCreator;
    private final ObjectMapper objectMapper;

    @PostMapping("/seed-arrangers")
    public ResponseEntity<Map<String, Object>> seedArrangers() {
        ClassPathResource resource = new ClassPathResource("dev-seed/arranger-catalog-seed.json");
        try (InputStream is = resource.getInputStream()) {
            JsonNode root = objectMapper.readTree(is);
            List<ArrangerCatalogPayload> payloads = new ArrayList<>();
            if (root.isArray()) {
                for (JsonNode node : root) {
                    payloads.add(objectMapper.treeToValue(node, ArrangerCatalogPayload.class));
                }
            } else {
                payloads.add(objectMapper.treeToValue(root, ArrangerCatalogPayload.class));
            }

            List<ArrangerImportPreview> results = new ArrayList<>();
            for (ArrangerCatalogPayload payload : payloads) {
                results.add(catalogImporter.commit(payload));
            }

            log.info("Seeded {} arranger keyboard catalog(s) from dev-seed/arranger-catalog-seed.json", results.size());
            return ResponseEntity.ok(Map.of(
                    "status", "success",
                    "keyboardsProcessed", results.size(),
                    "results", results
            ));
        } catch (Exception e) {
            log.error("Failed to seed arranger catalogs", e);
            return ResponseEntity.internalServerError().body(Map.of(
                    "status", "error",
                    "message", "Failed to seed arranger catalogs."
            ));
        }
    }

    @PostMapping("/seed-song-arranger-configs")
    public ResponseEntity<Map<String, Object>> seedSongArrangerConfigs() {
        ClassPathResource resource = new ClassPathResource("dev-seed/song-arranger-configs-seed.json");
        try (InputStream is = resource.getInputStream()) {
            SeedSongConfigEntry[] entries = objectMapper.readValue(is, SeedSongConfigEntry[].class);
            List<Song> songs = songRepository.findByUserId(DEFAULT_USER_ID);
            Map<String, Song> songByTitle = new HashMap<>();
            for (Song s : songs) {
                if (s.getTitle() != null) {
                    songByTitle.putIfAbsent(s.getTitle().trim().toLowerCase(), s);
                }
            }

            int created = 0;
            int skipped = 0;
            List<String> notes = new ArrayList<>();

            for (SeedSongConfigEntry entry : entries) {
                if (entry.getSongTitle() == null || entry.getKeyboardModel() == null) {
                    skipped++;
                    continue;
                }
                Song song = songByTitle.get(entry.getSongTitle().trim().toLowerCase());
                Optional<Keyboard> kbOpt = keyboardRepository.findByModelIgnoreCase(entry.getKeyboardModel());
                if (song == null || kbOpt.isEmpty()) {
                    skipped++;
                    notes.add("Skipped '" + entry.getSongTitle() + "' on '" + entry.getKeyboardModel()
                            + "' (missing song or keyboard)");
                    continue;
                }
                Keyboard kb = kbOpt.get();

                boolean duplicate = configRepository.findBySongId(song.getId()).stream()
                        .anyMatch(c -> kb.getId().equals(c.getKeyboardId())
                                && Objects.equals(c.getLabel(), entry.getLabel()));
                if (duplicate) {
                    skipped++;
                    continue;
                }

                Long styleId = null;
                if (entry.getStyleName() != null && !entry.getStyleName().isBlank()) {
                    styleId = styleRepository.findByKeyboardId(kb.getId()).stream()
                            .filter(s -> s.getName() != null
                                    && s.getName().equalsIgnoreCase(entry.getStyleName().trim()))
                            .map(KeyboardStyle::getId)
                            .findFirst()
                            .orElse(null);
                }

                Map<String, Voice> voicesByName = new HashMap<>();
                for (Voice v : voiceRepository.findByKeyboardId(kb.getId())) {
                    if (v.getName() != null) {
                        voicesByName.putIfAbsent(v.getName().trim().toLowerCase(), v);
                    }
                }

                List<ConfigVoice> configVoices = new ArrayList<>();
                if (entry.getVoices() != null) {
                    for (SeedVoiceRef ref : entry.getVoices()) {
                        if (ref.getVoiceName() == null || ref.getVoiceName().isBlank()) {
                            continue;
                        }
                        Voice matched = voicesByName.get(ref.getVoiceName().trim().toLowerCase());
                        configVoices.add(ConfigVoice.builder()
                                .part(ref.getPart())
                                .voiceId(matched != null ? matched.getId() : null)
                                .voiceName(matched != null ? matched.getName() : ref.getVoiceName().trim())
                                .build());
                    }
                }

                configCreator.createConfig(song.getId(), SongArrangerConfig.builder()
                        .keyboardId(kb.getId())
                        .label(entry.getLabel())
                        .isDefault(entry.isDefaultConfig())
                        .keyboardStyleId(styleId)
                        .otsSlot(entry.getOtsSlot())
                        .voices(configVoices)
                        .tempo(entry.getTempo())
                        .registration(entry.getRegistration())
                        .notes(entry.getNotes())
                        .build());
                created++;
            }

            log.info("Seeded {} song arranger config(s), skipped {}", created, skipped);
            return ResponseEntity.ok(Map.of(
                    "status", "success",
                    "created", created,
                    "skipped", skipped,
                    "notes", notes
            ));
        } catch (Exception e) {
            log.error("Failed to seed song arranger configs", e);
            return ResponseEntity.internalServerError().body(Map.of(
                    "status", "error",
                    "message", "Failed to seed song arranger configs."
            ));
        }
    }

    @Data
    public static class SeedSongConfigEntry {
        private String songTitle;
        private String keyboardModel;
        private String label;
        private boolean defaultConfig;
        private String styleName;
        private Integer otsSlot;
        private List<SeedVoiceRef> voices;
        private String tempo;
        private String registration;
        private String notes;
    }

    @Data
    public static class SeedVoiceRef {
        private String part;
        private String voiceName;
    }
}
