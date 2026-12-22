package com.songlistcreator.appengine.controller;

import com.songlistcreator.appengine.security.JwtCookieService;
import com.songlistcreator.core.domain.setlist.SetList;
import com.songlistcreator.core.domain.setlist.SetListEntry;
import com.songlistcreator.core.domain.setlist.SetListRepository;
import com.songlistcreator.core.domain.song.Song;
import com.songlistcreator.core.domain.song.SongRepository;
import com.songlistcreator.core.domain.user.AllowedUser;
import com.songlistcreator.core.domain.user.AllowedUserRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
@TestPropertySource(properties = {
        "app.auth.dev-mode=false",
        "app.auth.admin-emails=admin@test.com",
        "app.auth.jwt-secret=test-secret-key-at-least-32-characters-long"
})
class ExportAdminApiTest {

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
    private SetListRepository setListRepository;

    private Cookie authCookie(String email, String name) {
        String value = jwtCookieService.createSessionCookie(email, name, null).getValue();
        return new Cookie(JwtCookieService.COOKIE_NAME, value);
    }

    @Test
    void rejectsNonAdminUsers() throws Exception {
        allowedUserRepository.save(AllowedUser.builder()
                .email("editor@test.com")
                .note("Editor")
                .addedBy("admin@test.com")
                .addedAt(new Date())
                .build());
        Cookie editorCookie = authCookie("editor@test.com", "Editor");

        mockMvc.perform(get("/api/admin/export/songs"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/admin/export/setlists"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/admin/export/songs").cookie(editorCookie))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/export/setlists").cookie(editorCookie))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanExportSongsAndSetListsAsPrettyPrintedJson() throws Exception {
        Song savedSong = songRepository.save(Song.builder()
                .userId("default-user")
                .title("Export Test Hymn")
                .artist("Test Author")
                .key("G")
                .timeSignature("3/4")
                .tempo("72 BPM")
                .tags(List.of("Hymn", "Classic"))
                .lyrics("[G]Amazing grace how [C]sweet the [G]sound")
                .created(new Date())
                .modified(new Date())
                .createdBy("admin@test.com")
                .modifiedBy("admin@test.com")
                .build());

        SetList savedSetList = setListRepository.save(SetList.builder()
                .userId("default-user")
                .name("Export Sunday Set")
                .songs(List.of(new SetListEntry(savedSong.getId(), 2, null)))
                .createdBy("admin@test.com")
                .modifiedBy("admin@test.com")
                .build());

        Cookie adminCookie = authCookie("admin@test.com", "Admin");
        String today = LocalDate.now(ZoneOffset.UTC).toString();

        // Songs export
        MvcResult songsRes = mockMvc.perform(get("/api/admin/export/songs").cookie(adminCookie))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"songs-export-" + today + ".json\""))
                .andReturn();

        assertThat(songsRes.getResponse().getContentType()).startsWith("application/json");
        assertThat(songsRes.getResponse().getCharacterEncoding()).isEqualToIgnoringCase("UTF-8");
        String songsJson = songsRes.getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(songsJson).contains("\n  \"version\"");

        JsonNode songsRoot = objectMapper.readTree(songsJson);
        assertThat(songsRoot.get("exportedAt").asString()).isNotBlank();
        assertThat(songsRoot.get("version").asInt()).isEqualTo(1);
        assertThat(songsRoot.get("type").asString()).isEqualTo("songs");
        assertThat(songsRoot.get("count").asInt()).isEqualTo(songsRoot.get("songs").size());

        JsonNode matchedSong = null;
        for (JsonNode s : songsRoot.get("songs")) {
            if (s.get("id").asLong() == savedSong.getId()) {
                matchedSong = s;
                break;
            }
        }
        assertThat(matchedSong).isNotNull();
        assertThat(matchedSong.get("title").asString()).isEqualTo("Export Test Hymn");
        assertThat(matchedSong.get("lyrics").asString()).isEqualTo("[G]Amazing grace how [C]sweet the [G]sound");
        assertThat(matchedSong.get("tempo").asString()).isEqualTo("72 BPM");
        assertThat(matchedSong.get("timeSignature").asString()).isEqualTo("3/4");
        assertThat(matchedSong.get("createdBy").asString()).isEqualTo("admin@test.com");

        // Set lists export
        MvcResult setListsRes = mockMvc.perform(get("/api/admin/export/setlists").cookie(adminCookie))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"setlists-export-" + today + ".json\""))
                .andReturn();

        assertThat(setListsRes.getResponse().getContentType()).startsWith("application/json");
        String setListsJson = setListsRes.getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(setListsJson).contains("\n  \"version\"");

        JsonNode setListsRoot = objectMapper.readTree(setListsJson);
        assertThat(setListsRoot.get("exportedAt").asString()).isNotBlank();
        assertThat(setListsRoot.get("version").asInt()).isEqualTo(1);
        assertThat(setListsRoot.get("type").asString()).isEqualTo("setlists");
        assertThat(setListsRoot.get("count").asInt()).isEqualTo(setListsRoot.get("setLists").size());

        JsonNode matchedSetList = null;
        for (JsonNode sl : setListsRoot.get("setLists")) {
            if (sl.get("id").asLong() == savedSetList.getId()) {
                matchedSetList = sl;
                break;
            }
        }
        assertThat(matchedSetList).isNotNull();
        assertThat(matchedSetList.get("name").asString()).isEqualTo("Export Sunday Set");
        JsonNode entry = matchedSetList.get("songs").get(0);
        assertThat(entry.get("songId").asLong()).isEqualTo(savedSong.getId());
        assertThat(entry.get("transposition").asInt()).isEqualTo(2);
        assertThat(entry.has("lyrics")).isFalse();
        assertThat(matchedSetList.has("lyrics")).isFalse();
    }
}
