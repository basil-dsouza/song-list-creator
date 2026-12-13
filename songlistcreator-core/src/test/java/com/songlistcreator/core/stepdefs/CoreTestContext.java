package com.songlistcreator.core.stepdefs;

import com.songlistcreator.core.mock.InMemoryKeyboardRepository;
import com.songlistcreator.core.mock.InMemoryKeyboardStyleRepository;
import com.songlistcreator.core.mock.InMemorySetListRepository;
import com.songlistcreator.core.mock.InMemorySongArrangerConfigRepository;
import com.songlistcreator.core.mock.InMemorySongRepository;
import com.songlistcreator.core.mock.InMemoryVoiceRepository;

public class CoreTestContext {
    private final InMemorySongRepository songRepository = new InMemorySongRepository();
    private final InMemorySetListRepository setListRepository = new InMemorySetListRepository();
    private final InMemoryKeyboardRepository keyboardRepository = new InMemoryKeyboardRepository();
    private final InMemoryKeyboardStyleRepository styleRepository = new InMemoryKeyboardStyleRepository();
    private final InMemoryVoiceRepository voiceRepository = new InMemoryVoiceRepository();
    private final InMemorySongArrangerConfigRepository songArrangerConfigRepository = new InMemorySongArrangerConfigRepository();

    // Default user for testing
    private final String userId = "testUser";

    public InMemorySongRepository getSongRepository() {
        return songRepository;
    }

    public InMemorySetListRepository getSetListRepository() {
        return setListRepository;
    }

    public InMemoryKeyboardRepository getKeyboardRepository() {
        return keyboardRepository;
    }

    public InMemoryKeyboardStyleRepository getStyleRepository() {
        return styleRepository;
    }

    public InMemoryVoiceRepository getVoiceRepository() {
        return voiceRepository;
    }

    public InMemorySongArrangerConfigRepository getSongArrangerConfigRepository() {
        return songArrangerConfigRepository;
    }

    public String getUserId() {
        return userId;
    }

    public void reset() {
        songRepository.clear();
        setListRepository.clear();
        keyboardRepository.clear();
        styleRepository.clear();
        voiceRepository.clear();
        songArrangerConfigRepository.clear();
    }
}
