package com.songlistcreator.appengine.controller;

import com.songlistcreator.core.domain.song.Song;
import com.songlistcreator.core.application.song.create.SongCreator;
import com.songlistcreator.core.application.song.update.SongUpdater;
import com.songlistcreator.core.application.song.get.SongProvider;
import com.songlistcreator.core.application.song.list.SongsProvider;
import com.songlistcreator.core.application.song.search.SongSearcher;
import com.songlistcreator.core.application.song.delete.SongDeleter;
import com.songlistcreator.core.application.song.transpose.TransposedSongProvider;
import com.songlistcreator.core.application.song.format.ChordProConverter;
import com.songlistcreator.core.application.song.tags.SongTagsProvider;
import com.songlistcreator.core.application.song.tags.TagSummaryDTO;

import com.songlistcreator.appengine.security.CurrentUserHelper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/songs")
@RequiredArgsConstructor
public class SongController {

    private final SongCreator songCreator;
    private final SongUpdater songUpdater;
    private final SongProvider songProvider;
    private final SongsProvider songsProvider;
    private final SongSearcher songSearcher;
    private final SongDeleter songDeleter;
    private final TransposedSongProvider transposedSongProvider;
    private final ChordProConverter chordProConverter;
    private final SongTagsProvider songTagsProvider;

    private static final String DEFAULT_USER_ID = "default-user";

    @PostMapping
    public Song createSong(@RequestBody Song song) {
        return songCreator.createSong(song, DEFAULT_USER_ID, CurrentUserHelper.getCurrentUserEmail());
    }

    @PutMapping("/{id}")
    public ResponseEntity<Song> updateSong(@PathVariable Long id, @RequestBody Song song) {
        return songUpdater.updateSong(id, song, DEFAULT_USER_ID, CurrentUserHelper.getCurrentUserEmail())
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Song> getSong(@PathVariable Long id) {
        return songProvider.getSong(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    public List<Song> listSongs() {
        return songsProvider.listSongs(DEFAULT_USER_ID);
    }

    @GetMapping("/tags")
    public List<TagSummaryDTO> listTags() {
        return songTagsProvider.listTags(DEFAULT_USER_ID);
    }

    @GetMapping("/search")
    public List<Song> searchSongs(@RequestParam String title) {
        return songSearcher.searchSongs(DEFAULT_USER_ID, title);
    }

    @GetMapping("/{id}/transpose")
    public ResponseEntity<Song> getTransposedSong(@PathVariable Long id, @RequestParam int semitones) {
        return transposedSongProvider.getTransposedSong(id, semitones)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteSong(@PathVariable Long id) {
        songDeleter.deleteSong(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/format")
    public ResponseEntity<Map<String, String>> formatChords(@RequestBody(required = false) Map<String, String> request) {
        String text = request != null ? request.getOrDefault("text", "") : "";
        String formatted = chordProConverter.convertToChordPro(text);
        return ResponseEntity.ok(Map.of("formattedText", formatted));
    }
}
