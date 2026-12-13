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
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
class SongArrangerConfigApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void songArrangerConfigCrudSetListResolutionCascadeAndDevSeed() throws Exception {
        // 1. Seed arranger catalog
        mockMvc.perform(post("/api/admin/dev/seed-arrangers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("success"));

        // Find PSR-E583 keyboard & a style/voice
        JsonNode keyboards = objectMapper.readTree(
                mockMvc.perform(get("/api/keyboards")).andReturn().getResponse().getContentAsString());
        long psrId = -1;
        for (JsonNode item : keyboards) {
            if ("PSR-E583".equals(item.get("keyboard").get("model").asText())) {
                psrId = item.get("keyboard").get("id").asLong();
            }
        }
        assertThat(psrId).isPositive();

        JsonNode styles = objectMapper.readTree(
                mockMvc.perform(get("/api/keyboards/" + psrId + "/styles")).andReturn().getResponse().getContentAsString());
        long firstStyleId = styles.get(0).get("id").asLong();
        long secondStyleId = styles.get(1).get("id").asLong();

        // 2. Create songs (including "Shape of You" for dev seed test later)
        long songId = objectMapper.readTree(
                mockMvc.perform(post("/api/songs")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"title\":\"Shape of You\",\"artist\":\"Ed Sheeran\",\"key\":\"C#m\",\"lyrics\":\"[C#m]Test\"}"))
                        .andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString())
                .get("id").asLong();

        long songTwoId = objectMapper.readTree(
                mockMvc.perform(post("/api/songs")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"title\":\"Song Two\",\"artist\":\"Artist\",\"key\":\"C\",\"lyrics\":\"[C]Hello\"}"))
                        .andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString())
                .get("id").asLong();

        // 3. Create two configs on songId for PSR-E583
        String cfg1Json = """
                {
                  "keyboardId": %d,
                  "label": "Band",
                  "default": true,
                  "keyboardStyleId": %d,
                  "otsSlot": 1,
                  "voices": [{ "part": "R1", "voiceName": "Live! Grand Piano" }],
                  "tempo": "96",
                  "registration": "Bank 1 / Reg 1",
                  "notes": "Main A start"
                }
                """.formatted(psrId, firstStyleId);

        long cfg1Id = objectMapper.readTree(
                mockMvc.perform(post("/api/songs/" + songId + "/arranger-configs")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(cfg1Json))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.keyboardModel").value("PSR-E583"))
                        .andExpect(jsonPath("$.config.default").value(true))
                        .andReturn().getResponse().getContentAsString())
                .get("config").get("id").asLong();

        String cfg2Json = """
                {
                  "keyboardId": %d,
                  "label": "Acoustic",
                  "default": false,
                  "keyboardStyleId": %d
                }
                """.formatted(psrId, secondStyleId);

        long cfg2Id = objectMapper.readTree(
                mockMvc.perform(post("/api/songs/" + songId + "/arranger-configs")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(cfg2Json))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.config.default").value(false))
                        .andReturn().getResponse().getContentAsString())
                .get("config").get("id").asLong();

        // 4. Batch resolve endpoint (used by URL-only set lists)
        String resolvePayload = """
                {
                  "keyboardId": %d,
                  "entries": [
                    { "songId": %d, "arrangerConfigId": null },
                    { "songId": %d, "arrangerConfigId": %d },
                    { "songId": %d, "arrangerConfigId": -1 }
                  ]
                }
                """.formatted(psrId, songId, songId, cfg2Id, songId);

        mockMvc.perform(post("/api/arranger-configs/resolve")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(resolvePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].config.label").value("Band"))
                .andExpect(jsonPath("$[1].config.label").value("Acoustic"))
                .andExpect(jsonPath("$[2]").doesNotExist());

        // 5. Persisted SetList with keyboardId + explicit/auto/none entries
        String setListPayload = """
                {
                  "name": "Sunday Test",
                  "keyboardId": %d,
                  "songs": [
                    { "songId": %d, "transposition": 2, "arrangerConfigId": %d },
                    { "songId": %d, "transposition": 0, "arrangerConfigId": -1 }
                  ]
                }
                """.formatted(psrId, songId, cfg2Id, songTwoId);

        long setListId = objectMapper.readTree(
                mockMvc.perform(post("/api/setlists")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(setListPayload))
                        .andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString())
                .get("id").asLong();

        mockMvc.perform(get("/api/setlists/" + setListId + "/songs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].arrangerConfig.config.id").value(cfg2Id))
                .andExpect(jsonPath("$[1].arrangerConfig").doesNotExist());

        // 6. Usage endpoint & dev song-arranger-configs seed
        mockMvc.perform(post("/api/admin/dev/seed-song-arranger-configs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("success"))
                .andExpect(jsonPath("$.created").value(1));

        mockMvc.perform(get("/api/admin/keyboards/" + psrId + "/usage"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.songConfigCount").value(3));

        // 7. Cascade delete keyboard clears song configs while leaving song intact
        mockMvc.perform(delete("/api/admin/keyboards/" + psrId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/songs/" + songId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Shape of You"));

        mockMvc.perform(get("/api/songs/" + songId + "/arranger-configs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }
}
