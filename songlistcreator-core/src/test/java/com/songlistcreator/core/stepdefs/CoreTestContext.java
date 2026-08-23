package com.songlistcreator.core.stepdefs;

import com.songlistcreator.core.mock.InMemorySetListRepository;
import com.songlistcreator.core.mock.InMemorySongRepository;

public class CoreTestContext {
    private final InMemorySongRepository songRepository = new InMemorySongRepository();
    private final InMemorySetListRepository setListRepository = new InMemorySetListRepository();
    
    // Default user for testing
    private final String userId = "testUser";

    public InMemorySongRepository getSongRepository() {
        return songRepository;
    }

    public InMemorySetListRepository getSetListRepository() {
        return setListRepository;
    }
    
    public String getUserId() {
        return userId;
    }
    
    public void reset() {
        songRepository.clear();
        setListRepository.clear();
    }
}
