package com.songlistcreator.appengine.controller;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.songlistcreator.appengine.security.JwtCookieService;
import com.songlistcreator.core.domain.arranger.*;
import com.songlistcreator.core.domain.song.Song;
import com.songlistcreator.core.domain.song.SongRepository;
import com.songlistcreator.core.domain.user.AllowedUser;
import com.songlistcreator.core.domain.user.AllowedUserRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
@TestPropertySource(properties = {
        "app.auth.dev-mode=false",
        "app.auth.admin-emails=admin@test.com",
        "app.auth.jwt-secret=test-secret-key-at-least-32-characters-long"
})
class AiAdminApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtCookieService jwtCookieService;

    @Autowired
    private AllowedUserRepository allowedUserRepository;

    @Autowired
    private SongRepository songRepository;

    @Autowired
    private KeyboardRepository keyboardRepository;

    @Autowired
    private KeyboardStyleRepository styleRepository;

    @Autowired
    private VoiceRepository voiceRepository;

    private Cookie adminCookie;
    private Cookie editorCookie;

    @BeforeEach
    void setUp() {
        adminCookie = authCookie("admin@test.com", "Admin User");
        editorCookie = authCookie("editor@test.com", "Editor User");
        if (allowedUserRepository.findByEmail("editor@test.com").isEmpty()) {
            allowedUserRepository.save(AllowedUser.builder()
                    .email("editor@test.com")
                    .note("Editor User")
                    .addedAt(new Date())
                    .addedBy("admin@test.com")
                    .build());
        }
    }

    private Cookie authCookie(String email, String name) {
        String token = jwtCookieService.createSessionCookie(email, name, null).getValue();
        return new Cookie(JwtCookieService.COOKIE_NAME, token);
    }

    @Test
    void enforcesAdminOnlySecurityOnAiEndpoints() throws Exception {
        String body = """
                { "mode": "TAG_CLEANUP", "includeTaxonomyCleanup": true }
                """;

        // Anonymous -> 401
        mockMvc.perform(post("/api/admin/ai/prompt")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/admin/ai/song-config-status").param("keyboardId", "1"))
                .andExpect(status().isUnauthorized());

        // Editor -> 403
        mockMvc.perform(post("/api/admin/ai/prompt")
                        .cookie(editorCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/ai/song-config-status")
                        .cookie(editorCookie)
                        .param("keyboardId", "1"))
                .andExpect(status().isForbidden());

        // Admin -> 200
        mockMvc.perform(post("/api/admin/ai/prompt")
                        .cookie(adminCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mode").value("TAG_CLEANUP"))
                .andExpect(jsonPath("$.estimatedTokens").isNumber());
        mockMvc.perform(get("/api/admin/ai/song-config-status")
                        .cookie(adminCookie)
                        .param("keyboardId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.songIdsWithConfig").isArray());
    }

    @Test
    void metadataPromptAndApplyRespectsOnlyIfEmptyAndPreservesFields() throws Exception {
        Song song = songRepository.save(Song.builder()
                .userId("default-user")
                .title("Amazing Grace AI Test")
                .artist("John Newton")
                .key("G")
                .lyrics("[G]Amazing [C]grace how [G]sweet the sound")
                .rhythm("Waltz")
                .tags(List.of("Hymn"))
                .created(new Date())
                .modified(new Date())
                .build());

        String promptReq = """
                {
                  "mode": "METADATA",
                  "songIds": [%d],
                  "fields": ["artist", "tempo", "timeSignature"],
                  "onlyIfEmpty": true,
                  "lyricsMode": "SUMMARY"
                }
                """.formatted(song.getId());

        JsonNode promptRes = objectMapper.readTree(
                mockMvc.perform(post("/api/admin/ai/prompt")
                                .cookie(adminCookie)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(promptReq))
                        .andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString());

        assertThat(promptRes.get("prompt").asText())
                .contains("Amazing Grace AI Test")
                .contains("ONLY IF EMPTY")
                .contains("chords: G, C");
        assertThat(promptRes.get("estimatedTokens").asInt()).isGreaterThan(0);

        String applyReq = """
                {
                  "onlyIfEmpty": true,
                  "items": [
                    {
                      "songId": %d,
                      "fields": {
                        "artist": "Wrong Artist",
                        "tempo": "82 BPM",
                        "timeSignature": "3/4"
                      }
                    }
                  ]
                }
                """.formatted(song.getId());

        mockMvc.perform(post("/api/admin/ai/apply/metadata")
                        .cookie(adminCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(applyReq))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.updated").value(1))
                .andExpect(jsonPath("$.errors").isEmpty());

        Song updated = songRepository.findById(song.getId()).orElseThrow();
        assertThat(updated.getArtist()).isEqualTo("John Newton"); // kept because onlyIfEmpty=true
        assertThat(updated.getTempo()).isEqualTo("82 BPM");
        assertThat(updated.getTimeSignature()).isEqualTo("3/4");
        assertThat(updated.getLyrics()).isEqualTo("[G]Amazing [C]grace how [G]sweet the sound");
        assertThat(updated.getRhythm()).isEqualTo("Waltz");
        assertThat(updated.getModifiedBy()).isEqualTo("admin@test.com");
    }

    @Test
    void tagCleanupPromptAndApplyRenamesDeletesAndAddsSongTags() throws Exception {
        Song song = songRepository.save(Song.builder()
                .userId("default-user")
                .title("Tag Cleanup Song")
                .artist("Artist")
                .key("C")
                .tags(List.of("praise & worship", "OldTag"))
                .created(new Date())
                .modified(new Date())
                .build());

        String promptReq = """
                {
                  "mode": "TAG_CLEANUP",
                  "songIds": [%d],
                  "includeTaxonomyCleanup": true,
                  "includeSongSuggestions": true,
                  "suggestRemovals": true
                }
                """.formatted(song.getId());

        JsonNode promptRes = objectMapper.readTree(
                mockMvc.perform(post("/api/admin/ai/prompt")
                                .cookie(adminCookie)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(promptReq))
                        .andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString());

        assertThat(promptRes.get("prompt").asText())
                .contains("praise & worship")
                .contains("Tag Cleanup Song");

        String applyReq = """
                {
                  "taxonomyActions": [
                    { "action": "rename", "from": "praise & worship", "to": "Worship" },
                    { "action": "delete", "tag": "OldTag" }
                  ],
                  "songTagChanges": [
                    { "songId": %d, "addTags": ["Hymn"], "removeTags": [] }
                  ]
                }
                """.formatted(song.getId());

        mockMvc.perform(post("/api/admin/ai/apply/tags")
                        .cookie(adminCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(applyReq))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.errors").isEmpty());

        Song updated = songRepository.findById(song.getId()).orElseThrow();
        assertThat(updated.getTags()).containsExactly("Worship", "Hymn");
    }

    @Test
    void arrangerConfigPromptAndApplyValidatesCatalogAndReportsConfigStatus() throws Exception {
        Keyboard kb = keyboardRepository.save(Keyboard.builder()
                .manufacturer("Yamaha")
                .model("AiTestBoard")
                .build());
        KeyboardStyle style = styleRepository.save(KeyboardStyle.builder()
                .keyboardId(kb.getId())
                .name("6/8 Modern Ballad")
                .bankCategory("Ballad")
                .genre("Ballad")
                .timeSig("6/8")
                .defaultBpm(76)
                .bpmMin(65)
                .bpmMax(90)
                .otsEntries(List.of(OtsEntry.builder().slot(1).part("R1").voiceName("Live! Grand Piano").build()))
                .build());
        Voice voice = voiceRepository.save(Voice.builder()
                .keyboardId(kb.getId())
                .name("Live! Grand Piano")
                .bankCategory("Piano")
                .voiceType("Live!")
                .build());

        Song validSong = songRepository.save(Song.builder()
                .userId("default-user")
                .title("Ballad AI Valid")
                .artist("Artist")
                .key("C")
                .timeSignature("6/8")
                .created(new Date())
                .modified(new Date())
                .build());
        Song invalidSong = songRepository.save(Song.builder()
                .userId("default-user")
                .title("Ballad AI Invalid Style")
                .artist("Artist")
                .key("C")
                .created(new Date())
                .modified(new Date())
                .build());

        String promptReq = """
                {
                  "mode": "ARRANGER_CONFIG",
                  "keyboardId": %d,
                  "songIds": [%d, %d],
                  "stylePool": "ALL",
                  "voicePool": "ALL"
                }
                """.formatted(kb.getId(), validSong.getId(), invalidSong.getId());

        JsonNode promptRes = objectMapper.readTree(
                mockMvc.perform(post("/api/admin/ai/prompt")
                                .cookie(adminCookie)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(promptReq))
                        .andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString());

        assertThat(promptRes.get("prompt").asText())
                .contains(String.valueOf(style.getId()))
                .contains("6/8 Modern Ballad")
                .contains(String.valueOf(voice.getId()))
                .contains("Live! Grand Piano");

        String applyReq = """
                {
                  "keyboardId": %d,
                  "skipExisting": true,
                  "items": [
                    {
                      "songId": %d,
                      "label": "Slow Ballad",
                      "keyboardStyleId": %d,
                      "styleName": "6/8 Modern Ballad",
                      "otsSlot": 1,
                      "voices": [{ "part": "R1", "voiceId": %d, "voiceName": "Live! Grand Piano" }],
                      "tempo": "76 BPM",
                      "notes": "Main A intro"
                    },
                    {
                      "songId": %d,
                      "label": "Bad Style",
                      "keyboardStyleId": 9999999,
                      "styleName": "Nonexistent Style"
                    }
                  ]
                }
                """.formatted(kb.getId(), validSong.getId(), style.getId(), voice.getId(), invalidSong.getId());

        JsonNode applyRes = objectMapper.readTree(
                mockMvc.perform(post("/api/admin/ai/apply/arranger-configs")
                                .cookie(adminCookie)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(applyReq))
                        .andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString());

        assertThat(applyRes.get("created").asInt()).isEqualTo(1);
        assertThat(applyRes.get("errors").size()).isEqualTo(1);
        assertThat(applyRes.get("errors").get(0).asText()).contains("style not found");

        mockMvc.perform(get("/api/admin/ai/song-config-status")
                        .cookie(adminCookie)
                        .param("keyboardId", String.valueOf(kb.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.songIdsWithConfig[0]").value(validSong.getId()));
    }

    @Test
    void arrangerPromptAndApplyEnforceKeyboardHardwareCapabilities() throws Exception {
        Keyboard kb = keyboardRepository.save(Keyboard.builder()
                .manufacturer("Yamaha")
                .model("PSR-E583-CapTest")
                .series("PSR-E")
                .styleSections(List.of("Main A", "Main B"))
                .otsCount(1)
                .voiceParts(List.of("R1", "R2", "Left"))
                .build());
        KeyboardStyle style = styleRepository.save(KeyboardStyle.builder()
                .keyboardId(kb.getId())
                .name("8Beat Test")
                .bankCategory("Pop")
                .genre("Pop")
                .timeSig("4/4")
                .build());
        Song song = songRepository.save(Song.builder()
                .userId("default-user")
                .title("Capability Check Song")
                .artist("Artist")
                .key("C")
                .timeSignature("4/4")
                .created(new Date())
                .modified(new Date())
                .build());

        String promptReq = """
                {
                  "mode": "ARRANGER_CONFIG",
                  "keyboardId": %d,
                  "songIds": [%d],
                  "stylePool": "ALL",
                  "voicePool": "OTS_ONLY"
                }
                """.formatted(kb.getId(), song.getId());

        JsonNode promptRes = objectMapper.readTree(
                mockMvc.perform(post("/api/admin/ai/prompt")
                                .cookie(adminCookie)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(promptReq))
                        .andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString());

        String prompt = promptRes.get("prompt").asText();
        assertThat(prompt)
                .contains("Main A, Main B")
                .contains("OTS Slots: 1")
                .contains("R1, R2, Left")
                .doesNotContain("switch to Main C");

        String invalidOtsApply = """
                {
                  "keyboardId": %d,
                  "skipExisting": true,
                  "items": [
                    {
                      "songId": %d,
                      "label": "Invalid OTS",
                      "keyboardStyleId": %d,
                      "styleName": "8Beat Test",
                      "otsSlot": 2
                    }
                  ]
                }
                """.formatted(kb.getId(), song.getId(), style.getId());

        JsonNode applyRes = objectMapper.readTree(
                mockMvc.perform(post("/api/admin/ai/apply/arranger-configs")
                                .cookie(adminCookie)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(invalidOtsApply))
                        .andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString());

        assertThat(applyRes.get("created").asInt()).isZero();
        assertThat(applyRes.get("errors").size()).isEqualTo(1);
        assertThat(applyRes.get("errors").get(0).asText()).contains("between 1 and 1");
    }
}
