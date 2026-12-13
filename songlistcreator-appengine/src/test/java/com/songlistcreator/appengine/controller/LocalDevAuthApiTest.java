package com.songlistcreator.appengine.controller;

import jakarta.servlet.http.Cookie;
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
class LocalDevAuthApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void defaultsToAdminInLocalProfileAndSupportsDevRoleSwitching() throws Exception {
        // Default local request without cookie resolves to ADMIN
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(true))
                .andExpect(jsonPath("$.email").value("admin@local.dev"))
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.devMode").value(true));

        // Switch to ANONYMOUS (Guest) -> cookie persists guest mode and blocks writes
        MvcResult anonRes = mockMvc.perform(post("/api/auth/dev-login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"ANONYMOUS\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(false))
                .andExpect(jsonPath("$.role").value("ANONYMOUS"))
                .andReturn();

        Cookie anonCookie = anonRes.getResponse().getCookie("slc_auth");
        assertThat(anonCookie).isNotNull();

        mockMvc.perform(get("/api/auth/me").cookie(anonCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ANONYMOUS"));

        mockMvc.perform(post("/api/songs")
                        .cookie(anonCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Blocked\"}"))
                .andExpect(status().isUnauthorized());

        // Switch to VIEWER
        MvcResult viewerRes = mockMvc.perform(post("/api/auth/dev-login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"VIEWER\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("VIEWER"))
                .andReturn();
        Cookie viewerCookie = viewerRes.getResponse().getCookie("slc_auth");

        mockMvc.perform(post("/api/songs")
                        .cookie(viewerCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Viewer Blocked\"}"))
                .andExpect(status().isForbidden());

        // Switch to EDITOR
        MvcResult editorRes = mockMvc.perform(post("/api/auth/dev-login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"EDITOR\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("EDITOR"))
                .andReturn();
        Cookie editorCookie = editorRes.getResponse().getCookie("slc_auth");

        mockMvc.perform(get("/api/admin/allowed-users").cookie(editorCookie))
                .andExpect(status().isForbidden());

        // Switch back to ADMIN
        MvcResult adminRes = mockMvc.perform(post("/api/auth/dev-login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"ADMIN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andReturn();
        Cookie adminCookie = adminRes.getResponse().getCookie("slc_auth");

        mockMvc.perform(get("/api/admin/allowed-users").cookie(adminCookie))
                .andExpect(status().isOk());
    }
}
