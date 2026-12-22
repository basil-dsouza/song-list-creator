package com.songlistcreator.appengine.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.songlistcreator.appengine.security.JwtCookieService;
import com.songlistcreator.core.domain.arranger.Keyboard;
import com.songlistcreator.core.domain.arranger.KeyboardRepository;
import com.songlistcreator.core.domain.arranger.KeyboardStyle;
import com.songlistcreator.core.domain.arranger.KeyboardStyleRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
@TestPropertySource(properties = {
        "app.auth.dev-mode=false",
        "app.auth.admin-emails=admin@test.com",
        "app.auth.jwt-secret=test-secret-key-at-least-32-characters-long"
})
class AuthAndPermissionsApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtCookieService jwtCookieService;

    @Autowired
    private KeyboardRepository keyboardRepository;

    @Autowired
    private KeyboardStyleRepository styleRepository;

    private Cookie authCookie(String email, String name) {
        String token = jwtCookieService.createSessionCookie(email, name, null).getValue();
        return new Cookie(JwtCookieService.COOKIE_NAME, token);
    }

    @Test
    void enforcesRoleMatrixAuditFieldsAndImmediateRevocation() throws Exception {
        Keyboard kb = keyboardRepository.save(Keyboard.builder()
                .manufacturer("Yamaha")
                .model("AuthTestBoard")
                .build());
        KeyboardStyle style = styleRepository.save(KeyboardStyle.builder()
                .keyboardId(kb.getId())
                .name("Test Ballad")
                .bankCategory("Ballad")
                .build());

        Cookie viewerCookie = authCookie("viewer@test.com", "Test Viewer");
        Cookie editorCookie = authCookie("editor@test.com", "Test Editor");
        Cookie secondEditorCookie = authCookie("second@test.com", "Second Editor");
        Cookie adminCookie = authCookie("admin@test.com", "Test Admin");

        // 1. Anonymous user: reads & arranger resolve allowed; writes -> 401
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(false))
                .andExpect(jsonPath("$.role").value("ANONYMOUS"));

        mockMvc.perform(get("/api/songs")).andExpect(status().isOk());
        mockMvc.perform(get("/api/setlists")).andExpect(status().isOk());
        mockMvc.perform(get("/api/keyboards")).andExpect(status().isOk());
        mockMvc.perform(post("/api/arranger-configs/resolve")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"entries\":[]}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/songs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Blocked Song\"}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(put("/api/keyboards/" + kb.getId() + "/styles/" + style.getId() + "/favorite")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"favorite\":true}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/admin/allowed-users"))
                .andExpect(status().isUnauthorized());

        // 2. Viewer: authenticated but not allowlisted -> favorite, editor & admin blocked (403)
        mockMvc.perform(get("/api/auth/me").cookie(viewerCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(true))
                .andExpect(jsonPath("$.role").value("VIEWER"));

        mockMvc.perform(put("/api/keyboards/" + kb.getId() + "/styles/" + style.getId() + "/favorite")
                        .cookie(viewerCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"favorite\":true}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/songs")
                        .cookie(viewerCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Viewer Song\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/setlists")
                        .cookie(viewerCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Viewer Set\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/allowed-users").cookie(viewerCookie))
                .andExpect(status().isForbidden());

        // 3. Admin adds editor@test.com and second@test.com to allowlist
        mockMvc.perform(post("/api/admin/allowed-users")
                        .cookie(adminCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"editor@test.com\",\"note\":\"Lead\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("editor@test.com"))
                .andExpect(jsonPath("$.addedBy").value("admin@test.com"));

        mockMvc.perform(post("/api/admin/allowed-users")
                        .cookie(adminCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"second@test.com\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/admin/allowed-users").cookie(adminCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.adminEmails[0]").value("admin@test.com"))
                .andExpect(jsonPath("$.allowedUsers.length()").value(2));

        // 4. Editor can toggle favorites and create/update songs, setlists, and song arranger configs; audit fields tracked
        mockMvc.perform(get("/api/auth/me").cookie(editorCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("EDITOR"));

        mockMvc.perform(put("/api/keyboards/" + kb.getId() + "/styles/" + style.getId() + "/favorite")
                        .cookie(editorCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"favorite\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.favorite").value(true));

        // Invalid referenceUrl scheme is rejected with 400
        mockMvc.perform(post("/api/songs")
                        .cookie(editorCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Bad URL Song\",\"referenceUrl\":\"javascript:alert(1)\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());

        // Malformed JSON payload returns 400 via GlobalExceptionHandler
        mockMvc.perform(post("/api/songs")
                        .cookie(editorCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{not-valid-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());

        // Security headers (CSP + Referrer-Policy)
        mockMvc.perform(get("/api/songs"))
                .andExpect(status().isOk())
                .andExpect(header().exists("Content-Security-Policy"))
                .andExpect(header().string("Referrer-Policy", "strict-origin-when-cross-origin"));

        // CORS: untrusted origin is rejected; local Vite origin is allowed in local profile
        mockMvc.perform(get("/api/songs").header("Origin", "https://evil.example.com"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));

        mockMvc.perform(get("/api/songs").header("Origin", "http://localhost:5173"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"))
                .andExpect(header().string("Access-Control-Allow-Credentials", "true"));

        // SPA fallback excludes /api/** and forwards non-API routes to /index.html
        mockMvc.perform(get("/api/does-not-exist").cookie(adminCookie))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/songs/1/does-not-exist").cookie(adminCookie))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/does-not-exist").cookie(adminCookie))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/song/123"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/index.html"));
        mockMvc.perform(get("/a/b/c/d"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/index.html"));

        JsonNode createdSong = objectMapper.readTree(
                mockMvc.perform(post("/api/songs")
                                .cookie(editorCookie)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"title\":\"Amazing Grace\",\"artist\":\"Traditional\",\"key\":\"G\"}"))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.createdBy").value("editor@test.com"))
                        .andExpect(jsonPath("$.modifiedBy").value("editor@test.com"))
                        .andReturn().getResponse().getContentAsString());

        long songId = createdSong.get("id").asLong();

        mockMvc.perform(put("/api/songs/" + songId)
                        .cookie(secondEditorCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Amazing Grace (Live)\",\"artist\":\"Traditional\",\"key\":\"A\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.createdBy").value("editor@test.com"))
                .andExpect(jsonPath("$.modifiedBy").value("second@test.com"));

        mockMvc.perform(post("/api/songs/" + songId + "/arranger-configs")
                        .cookie(editorCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"keyboardId\":" + kb.getId() + ",\"label\":\"Default\",\"keyboardStyleId\":" + style.getId() + "}"))
                .andExpect(status().isOk());

        JsonNode createdSetList = objectMapper.readTree(
                mockMvc.perform(post("/api/setlists")
                                .cookie(editorCookie)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"name\":\"Morning Service\"}"))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.createdBy").value("editor@test.com"))
                        .andExpect(jsonPath("$.modifiedBy").value("editor@test.com"))
                        .andReturn().getResponse().getContentAsString());

        long setListId = createdSetList.get("id").asLong();
        mockMvc.perform(put("/api/setlists/" + setListId)
                        .cookie(secondEditorCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Evening Service\",\"songs\":[]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.createdBy").value("editor@test.com"))
                .andExpect(jsonPath("$.modifiedBy").value("second@test.com"));

        // Editor cannot access admin or migration endpoints
        mockMvc.perform(get("/api/admin/allowed-users").cookie(editorCookie))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/migration/run-songs").cookie(editorCookie))
                .andExpect(status().isForbidden());

        // 5. Immediate revocation: Admin removes editor@test.com; existing cookie immediately gets 403
        mockMvc.perform(delete("/api/admin/allowed-users")
                        .param("email", "editor@test.com")
                        .cookie(adminCookie))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/auth/me").cookie(editorCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("VIEWER"));

        mockMvc.perform(post("/api/songs")
                        .cookie(editorCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Revoked Attempt\"}"))
                .andExpect(status().isForbidden());

        // Cleanup: cascade=false blocks deleting keyboard referenced by a song arranger config
        mockMvc.perform(delete("/api/admin/keyboards/" + kb.getId() + "?cascade=false").cookie(adminCookie))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
        mockMvc.perform(delete("/api/songs/" + songId).cookie(adminCookie)).andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/setlists/" + setListId).cookie(adminCookie)).andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/admin/keyboards/" + kb.getId() + "?cascade=true").cookie(adminCookie))
                .andExpect(status().isNoContent());
        assertThat(style.getId()).isPositive();
    }
}
