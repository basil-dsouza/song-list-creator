package com.songlistcreator.appengine.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
class SongTagsAndMetadataApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void tempoTimeSignatureAndTagManagementApis() throws Exception {
        // 1. Create song with tempo, timeSignature, genre, rhythm, and tags
        String song1 = """
                {
                  "title": "Silent Night",
                  "artist": "Traditional",
                  "key": "C",
                  "timeSignature": " 3/4 ",
                  "tempo": " 68 BPM ",
                  "genre": "Hymn",
                  "rhythm": "Waltz",
                  "tags": ["Christmas", "4/4", "Xmas"]
                }
                """;
        JsonNode created1 = objectMapper.readTree(
                mockMvc.perform(post("/api/songs")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(song1))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.timeSignature").value("3/4"))
                        .andExpect(jsonPath("$.tempo").value("68 BPM"))
                        .andReturn().getResponse().getContentAsString());

        long id1 = created1.get("id").asLong();

        // 2. Create second song with case-insensitive tag match ("christmas" -> "Christmas")
        String song2 = """
                {
                  "title": "Jingle Bells",
                  "artist": "James Lord Pierpont",
                  "key": "G",
                  "timeSignature": "4/4",
                  "tempo": "Fast",
                  "tags": ["christmas", "4/4"]
                }
                """;
        mockMvc.perform(post("/api/songs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(song2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tags[0]").value("Christmas"));

        // 3. Update song1 leaving genre & rhythm omitted -> preserved!
        String update1 = """
                {
                  "title": "Silent Night",
                  "artist": "Traditional",
                  "key": "C",
                  "timeSignature": "6/8",
                  "tempo": "Slow",
                  "tags": ["Christmas", "4/4", "Xmas"]
                }
                """;
        mockMvc.perform(put("/api/songs/" + id1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(update1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.timeSignature").value("6/8"))
                .andExpect(jsonPath("$.tempo").value("Slow"))
                .andExpect(jsonPath("$.genre").value("Hymn"))
                .andExpect(jsonPath("$.rhythm").value("Waltz"));

        // 4. List tags
        mockMvc.perform(get("/api/songs/tags"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.name == 'Christmas')].count").value(2))
                .andExpect(jsonPath("$[?(@.name == '4/4')].count").value(2))
                .andExpect(jsonPath("$[?(@.name == 'Xmas')].count").value(1));

        // 5. Merge "Xmas" -> "Christmas" (deduplicated on song1)
        mockMvc.perform(put("/api/admin/tags/rename")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"oldTag\":\"Xmas\",\"newTag\":\"Christmas\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.updatedSongs").value(1));

        JsonNode updatedSong1 = objectMapper.readTree(
                mockMvc.perform(get("/api/songs/" + id1))
                        .andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString());
        assertThat(updatedSong1.get("tags")).hasSize(2);

        // 6. Delete tag "4/4" (tests slash character via query param)
        mockMvc.perform(delete("/api/admin/tags").param("tag", "4/4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.updatedSongs").value(2));

        mockMvc.perform(get("/api/songs/tags"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.name == '4/4')]").isEmpty());
    }
}
