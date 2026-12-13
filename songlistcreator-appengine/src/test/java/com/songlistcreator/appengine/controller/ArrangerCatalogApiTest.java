package com.songlistcreator.appengine.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
class ArrangerCatalogApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void importPreviewCommitExportAndFavoriteFlow() throws Exception {
        String payload = """
                {
                  "keyboard": {
                    "manufacturer": "Yamaha",
                    "model": "PSR-SX700",
                    "series": "PSR-SX"
                  },
                  "voices": [
                    {
                      "slotNumber": 1,
                      "bankCategory": "Piano",
                      "bankPage": 1,
                      "name": "CFX Concert Grand",
                      "voiceType": "S.Art!",
                      "tags": ["concert", "warm"]
                    }
                  ],
                  "styles": [
                    {
                      "slotNumber": 10,
                      "bankCategory": "Pop&Rock",
                      "bankPage": 1,
                      "name": "Acoustic Pop",
                      "styleClass": "Pro",
                      "genre": "Pop",
                      "timeSig": "4/4",
                      "feel": "straight",
                      "defaultBpm": 110,
                      "bpmMin": 90,
                      "bpmMax": 130,
                      "energyTags": ["bright"],
                      "otsEntries": [
                        { "slot": 1, "part": "R1", "voiceName": "cfx concert grand" }
                      ]
                    }
                  ]
                }
                """;

        // Preview
        mockMvc.perform(post("/api/admin/keyboards/import/preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.keyboardAction").value("CREATE"))
                .andExpect(jsonPath("$.voicesToCreate").value(1))
                .andExpect(jsonPath("$.stylesToCreate").value(1));

        // Commit
        MvcResult importRes = mockMvc.perform(post("/api/admin/keyboards/import")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andReturn();

        long keyboardId = objectMapper.readTree(importRes.getResponse().getContentAsString())
                .get("keyboardId").asLong();

        // List keyboards
        mockMvc.perform(get("/api/keyboards"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.keyboard.model == 'PSR-SX700')].styleCount").value(1));

        // List styles & toggle favorite
        MvcResult stylesRes = mockMvc.perform(get("/api/keyboards/" + keyboardId + "/styles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].otsEntries[0].voiceName").value("CFX Concert Grand"))
                .andReturn();

        long styleId = objectMapper.readTree(stylesRes.getResponse().getContentAsString())
                .get(0).get("id").asLong();

        mockMvc.perform(put("/api/keyboards/" + keyboardId + "/styles/" + styleId + "/favorite")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"favorite\": true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.favorite").value(true));

        // List voices & toggle favorite
        MvcResult voicesRes = mockMvc.perform(get("/api/keyboards/" + keyboardId + "/voices"))
                .andExpect(status().isOk())
                .andReturn();
        long voiceId = objectMapper.readTree(voicesRes.getResponse().getContentAsString())
                .get(0).get("id").asLong();

        mockMvc.perform(put("/api/keyboards/" + keyboardId + "/voices/" + voiceId + "/favorite")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"favorite\": true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.favorite").value(true));

        // Export JSON
        MvcResult exportRes = mockMvc.perform(get("/api/admin/keyboards/" + keyboardId + "/export"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("psr-sx700-catalog-")))
                .andReturn();
        JsonNode exported = objectMapper.readTree(exportRes.getResponse().getContentAsString());
        assertThat(exported.get("keyboard").get("model").asText()).isEqualTo("PSR-SX700");
        assertThat(exported.get("voices")).hasSize(1);
        assertThat(exported.get("styles")).hasSize(1);

        // Dev seed endpoint
        mockMvc.perform(post("/api/admin/dev/seed-arrangers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("success"))
                .andExpect(jsonPath("$.keyboardsProcessed").value(2));
    }

    @Test
    void invalidImportReturnsBadRequestWithErrors() throws Exception {
        String invalidPayload = """
                {
                  "keyboard": { "model": "BadBoard" },
                  "styles": [
                    {
                      "slotNumber": 1,
                      "bankCategory": "Pop",
                      "name": "Broken",
                      "genre": "Pop",
                      "bpmMin": 150,
                      "bpmMax": 100
                    }
                  ]
                }
                """;

        mockMvc.perform(post("/api/admin/keyboards/import")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.valid").value(false))
                .andExpect(jsonPath("$.errors").isNotEmpty());
    }
}
