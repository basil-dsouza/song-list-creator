package com.songlistcreator.appengine.repository;

import com.songlistcreator.core.domain.song.Song;
import com.songlistcreator.core.domain.song.SongRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

@Repository
@Profile("local")
public class InMemorySongRepository implements SongRepository {

    private final Map<Long, Song> store = new ConcurrentHashMap<>();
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
    public List<Song> saveAll(List<Song> songs) {
        if (songs == null || songs.isEmpty()) {
            return Collections.emptyList();
        }
        List<Song> saved = new ArrayList<>(songs.size());
        for (Song song : songs) {
            saved.add(save(song));
        }
        return saved;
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
                .filter(s -> Objects.equals(s.getUserId(), userId))
                .collect(Collectors.toList());
    }

    @Override
    public List<Song> findByUserIdAndTitle(String userId, String title) {
        if (title == null) {
            return Collections.emptyList();
        }
        String needle = title.toLowerCase(Locale.ROOT);
        return store.values().stream()
                .filter(s -> Objects.equals(s.getUserId(), userId))
                .filter(s -> s.getTitle() != null && s.getTitle().toLowerCase(Locale.ROOT).contains(needle))
                .collect(Collectors.toList());
    }

    @Override
    public List<Song> findByUserIdAndArtist(String userId, String artist) {
        if (artist == null) {
            return Collections.emptyList();
        }
        String needle = artist.toLowerCase(Locale.ROOT);
        return store.values().stream()
                .filter(s -> Objects.equals(s.getUserId(), userId))
                .filter(s -> s.getArtist() != null && s.getArtist().toLowerCase(Locale.ROOT).contains(needle))
                .collect(Collectors.toList());
    }

    @Override
    public List<Song> findByUserIdAndTag(String userId, String tag) {
        return store.values().stream()
                .filter(s -> Objects.equals(s.getUserId(), userId))
                .filter(s -> s.getTags() != null && s.getTags().contains(tag))
                .collect(Collectors.toList());
    }

    @Override
    public List<Song> findByIds(List<Long> ids) {
        return ids.stream()
                .map(store::get)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }
}
