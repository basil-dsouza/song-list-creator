package com.songlistcreator.appengine.controller;

import com.songlistcreator.core.application.setlist.list.SetListsProvider;
import com.songlistcreator.core.application.song.list.SongsProvider;
import com.songlistcreator.core.domain.setlist.SetList;
import com.songlistcreator.core.domain.song.Song;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/export")
@RequiredArgsConstructor
public class ExportAdminController {

    private static final String DEFAULT_USER_ID = "default-user";

    private final SongsProvider songsProvider;
    private final SetListsProvider setListsProvider;
    private final ObjectMapper objectMapper;

    @GetMapping("/songs")
    public ResponseEntity<byte[]> exportSongs() {
        List<Song> songs = songsProvider.listSongs(DEFAULT_USER_ID);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("exportedAt", Instant.now().truncatedTo(ChronoUnit.SECONDS).toString());
        payload.put("version", 1);
        payload.put("type", "songs");
        payload.put("count", songs.size());
        payload.put("songs", songs);
        return buildJsonDownloadResponse(payload, "songs-export-" + LocalDate.now(ZoneOffset.UTC) + ".json");
    }

    @GetMapping("/setlists")
    public ResponseEntity<byte[]> exportSetLists() {
        List<SetList> setLists = setListsProvider.listSetLists(DEFAULT_USER_ID);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("exportedAt", Instant.now().truncatedTo(ChronoUnit.SECONDS).toString());
        payload.put("version", 1);
        payload.put("type", "setlists");
        payload.put("count", setLists.size());
        payload.put("setLists", setLists);
        return buildJsonDownloadResponse(payload, "setlists-export-" + LocalDate.now(ZoneOffset.UTC) + ".json");
    }

    private ResponseEntity<byte[]> buildJsonDownloadResponse(Map<String, Object> payload, String filename) {
        byte[] jsonBytes = objectMapper.writerWithDefaultPrettyPrinter()
                .writeValueAsString(payload)
                .getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(new MediaType(MediaType.APPLICATION_JSON, StandardCharsets.UTF_8))
                .body(jsonBytes);
    }
}
