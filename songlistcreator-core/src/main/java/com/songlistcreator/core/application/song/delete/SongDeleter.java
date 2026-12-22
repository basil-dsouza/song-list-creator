package com.songlistcreator.core.application.song.delete;

import com.songlistcreator.core.domain.setlist.SetList;
import com.songlistcreator.core.domain.setlist.SetListEntry;
import com.songlistcreator.core.domain.setlist.SetListRepository;
import com.songlistcreator.core.domain.song.SongArrangerConfigRepository;
import com.songlistcreator.core.domain.song.SongRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Slf4j
@RequiredArgsConstructor
public class SongDeleter {
    private final SongRepository songRepository;
    private final SongArrangerConfigRepository arrangerConfigRepository;
    private final SetListRepository setListRepository;

    public void deleteSong(Long id) {
        List<SetList> modifiedSetLists = new ArrayList<>();
        for (SetList setList : setListRepository.findAll()) {
            List<SetListEntry> songs = setList.getSongs();
            if (songs == null || songs.isEmpty()) {
                continue;
            }
            List<SetListEntry> remaining = songs.stream()
                    .filter(entry -> !Objects.equals(entry.getSongId(), id))
                    .toList();
            if (remaining.size() != songs.size()) {
                setList.setSongs(new ArrayList<>(remaining));
                modifiedSetLists.add(setList);
            }
        }
        if (!modifiedSetLists.isEmpty()) {
            setListRepository.saveAll(modifiedSetLists);
        }

        arrangerConfigRepository.deleteBySongId(id);
        songRepository.deleteById(id);
        log.info("Deleted Song [ID={}], cascaded arranger configs, and cleaned {} set list(s)",
                id, modifiedSetLists.size());
    }
}
