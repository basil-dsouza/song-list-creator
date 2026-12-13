package com.songlistcreator.appengine.controller;

import com.songlistcreator.core.domain.setlist.SetList;
import com.songlistcreator.core.domain.setlist.SetListEntry;
import com.songlistcreator.core.application.setlist.create.SetListCreator;
import com.songlistcreator.core.application.setlist.get.SetListProvider;
import com.songlistcreator.core.application.setlist.list.SetListsProvider;
import com.songlistcreator.core.application.setlist.update.SetListUpdater;
import com.songlistcreator.core.application.setlist.delete.SetListDeleter;
import com.songlistcreator.core.application.setlist.add_song.SetListSongAdder;
import com.songlistcreator.core.application.setlist.remove_song.SetListSongRemover;
import com.songlistcreator.core.application.setlist.get_songs.SetListSongsProvider;
import com.songlistcreator.core.application.setlist.get_songs.SetListSongDTO;

import com.songlistcreator.appengine.security.CurrentUserHelper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/setlists")
@RequiredArgsConstructor
public class SetListController {

    private final SetListCreator setListCreator;
    private final SetListProvider setListProvider;
    private final SetListsProvider setListsProvider;
    private final SetListUpdater setListUpdater;
    private final SetListDeleter setListDeleter;
    private final SetListSongAdder setListSongAdder;
    private final SetListSongRemover setListSongRemover;
    private final SetListSongsProvider setListSongsProvider;

    private static final String DEFAULT_USER_ID = "default-user";

    @PostMapping
    public SetList createSetList(@RequestBody SetList setList) {
        return setListCreator.createSetList(setList, DEFAULT_USER_ID, CurrentUserHelper.getCurrentUserEmail());
    }

    @GetMapping("/{id}")
    public ResponseEntity<SetList> getSetList(@PathVariable Long id) {
        return setListProvider.getSetList(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    public List<SetList> listSetLists() {
        return setListsProvider.listSetLists(DEFAULT_USER_ID);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteSetList(@PathVariable Long id) {
        setListDeleter.deleteSetList(id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}")
    public ResponseEntity<SetList> updateSetList(@PathVariable Long id, @RequestBody SetList setList) {
        return setListUpdater.updateSetList(id, setList, DEFAULT_USER_ID, CurrentUserHelper.getCurrentUserEmail())
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/songs/{songId}")
    public ResponseEntity<SetList> addSong(
            @PathVariable Long id,
            @PathVariable Long songId,
            @RequestParam(required = false) Long arrangerConfigId) {
        return setListSongAdder.addSongToSetList(id, songId, arrangerConfigId, DEFAULT_USER_ID)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}/songs/{songId}")
    public ResponseEntity<SetList> removeSong(@PathVariable Long id, @PathVariable Long songId) {
        return setListSongRemover.removeSongFromSetList(id, songId, DEFAULT_USER_ID)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}/songs/{songId}")
    public ResponseEntity<SetList> updateSong(@PathVariable Long id, @PathVariable Long songId,
            @RequestBody SetListEntry entry) {
        return setListProvider.getSetList(id)
                .filter(sl -> sl.getUserId().equals(DEFAULT_USER_ID))
                .map(setList -> {
                    if (setList.getSongs() != null) {
                        setList.getSongs().stream()
                                .filter(e -> e.getSongId().equals(songId))
                                .findFirst()
                                .ifPresent(e -> {
                                    e.setTransposition(entry.getTransposition());
                                    e.setArrangerConfigId(entry.getArrangerConfigId());
                                });
                        setListUpdater.updateSetList(id, setList, DEFAULT_USER_ID, CurrentUserHelper.getCurrentUserEmail());
                    }
                    return ResponseEntity.ok(setList);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{id}/songs")
    public List<SetListSongDTO> getSongsInSetList(@PathVariable Long id) {
        return setListSongsProvider.getSongsInSetList(id);
    }
}
