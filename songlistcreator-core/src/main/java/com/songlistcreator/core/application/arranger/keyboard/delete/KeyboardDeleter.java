package com.songlistcreator.core.application.arranger.keyboard.delete;

import com.songlistcreator.core.domain.arranger.KeyboardRepository;
import com.songlistcreator.core.domain.arranger.KeyboardStyleRepository;
import com.songlistcreator.core.domain.arranger.VoiceRepository;
import com.songlistcreator.core.domain.setlist.SetList;
import com.songlistcreator.core.domain.setlist.SetListEntry;
import com.songlistcreator.core.domain.setlist.SetListRepository;
import com.songlistcreator.core.domain.song.SongArrangerConfig;
import com.songlistcreator.core.domain.song.SongArrangerConfigRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@RequiredArgsConstructor
public class KeyboardDeleter {
    private final KeyboardRepository keyboardRepository;
    private final KeyboardStyleRepository styleRepository;
    private final VoiceRepository voiceRepository;
    private final SongArrangerConfigRepository songArrangerConfigRepository;
    private final SetListRepository setListRepository;

    public void deleteKeyboard(Long id) {
        Set<Long> deletedConfigIds = songArrangerConfigRepository.findByKeyboardId(id).stream()
                .map(SongArrangerConfig::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        List<SetList> modifiedSetLists = new ArrayList<>();
        for (SetList setList : setListRepository.findAll()) {
            boolean modified = false;
            if (Objects.equals(setList.getKeyboardId(), id)) {
                setList.setKeyboardId(null);
                modified = true;
            }
            if (setList.getSongs() != null && !deletedConfigIds.isEmpty()) {
                for (SetListEntry entry : setList.getSongs()) {
                    if (entry.getArrangerConfigId() != null
                            && deletedConfigIds.contains(entry.getArrangerConfigId())) {
                        entry.setArrangerConfigId(null);
                        modified = true;
                    }
                }
            }
            if (modified) {
                modifiedSetLists.add(setList);
            }
        }
        if (!modifiedSetLists.isEmpty()) {
            setListRepository.saveAll(modifiedSetLists);
        }

        songArrangerConfigRepository.deleteByKeyboardId(id);
        styleRepository.deleteByKeyboardId(id);
        voiceRepository.deleteByKeyboardId(id);
        keyboardRepository.deleteById(id);
        log.info("Deleted Keyboard [ID={}], cascaded styles/voices/configs, and cleaned {} set list(s)",
                id, modifiedSetLists.size());
    }
}
