package com.songlistcreator.core.mock;

import com.songlistcreator.core.domain.song.Song;
import com.songlistcreator.core.domain.song.SongRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

public class InMemorySongRepository implements SongRepository {

    private final ConcurrentHashMap<Long, Song> store = new ConcurrentHashMap<>();
    private final AtomicLong idGenerator = new AtomicLong(1);

    @Override
    public Song save(Song song) {
        if (song.getId() == null) {
            song.setId(idGenerator.getAndIncrement());
        }
        store.put(song.getId(), song);
        return song;
    }

    @Override
    public Optional<Song> findById(Long id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public void deleteById(Long id) {
        store.remove(id);
    }

    @Override
    public List<Song> findByUserId(String userId) {
        return store.values().stream()
                .filter(s -> userId.equals(s.getUserId()))
                .collect(Collectors.toList());
    }

    @Override
    public List<Song> findByUserIdAndTitle(String userId, String title) {
        return store.values().stream()
                .filter(s -> userId.equals(s.getUserId()) && title.equalsIgnoreCase(s.getTitle()))
                .collect(Collectors.toList());
    }

    @Override
    public List<Song> findByUserIdAndArtist(String userId, String artist) {
        return store.values().stream()
                .filter(s -> userId.equals(s.getUserId()) && artist.equalsIgnoreCase(s.getArtist()))
                .collect(Collectors.toList());
    }

    @Override
    public List<Song> findByUserIdAndTag(String userId, String tag) {
        return store.values().stream()
                .filter(s -> userId.equals(s.getUserId()) && s.getTags() != null && s.getTags().contains(tag))
                .collect(Collectors.toList());
    }

    @Override
    public List<Song> findByIds(List<Long> ids) {
        return ids.stream()
                .map(store::get)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toList());
    }
    
    public void clear() {
        store.clear();
    }
    
    public List<Song> findAll() {
        return new ArrayList<>(store.values());
    }
}
