package com.songlistcreator.appengine.repository;

import com.songlistcreator.core.domain.song.SongArrangerConfig;
import com.songlistcreator.core.domain.song.SongArrangerConfigRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

@Repository
@Profile("local")
public class InMemorySongArrangerConfigRepository implements SongArrangerConfigRepository {

    private final Map<Long, SongArrangerConfig> store = new ConcurrentHashMap<>();
    private final AtomicLong idGenerator = new AtomicLong(1);

    @Override
    public SongArrangerConfig save(SongArrangerConfig config) {
        if (config.getId() == null) {
            config.setId(idGenerator.getAndIncrement());
        }
        store.put(config.getId(), config);
        return config;
    }

    @Override
    public List<SongArrangerConfig> saveAll(List<SongArrangerConfig> configs) {
        if (configs == null) {
            return List.of();
        }
        return configs.stream().map(this::save).collect(Collectors.toList());
    }

    @Override
    public Optional<SongArrangerConfig> findById(Long id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public List<SongArrangerConfig> findByIds(List<Long> ids) {
        if (ids == null) {
            return List.of();
        }
        return ids.stream().map(store::get).filter(Objects::nonNull).collect(Collectors.toList());
    }

    @Override
    public List<SongArrangerConfig> findBySongId(Long songId) {
        return store.values().stream()
                .filter(c -> Objects.equals(c.getSongId(), songId))
                .collect(Collectors.toList());
    }

    @Override
    public List<SongArrangerConfig> findBySongIds(List<Long> songIds) {
        if (songIds == null) {
            return List.of();
        }
        Set<Long> set = new HashSet<>(songIds);
        return store.values().stream()
                .filter(c -> set.contains(c.getSongId()))
                .collect(Collectors.toList());
    }

    @Override
    public List<SongArrangerConfig> findByKeyboardId(Long keyboardId) {
        return store.values().stream()
                .filter(c -> Objects.equals(c.getKeyboardId(), keyboardId))
                .collect(Collectors.toList());
    }

    @Override
    public long countByKeyboardId(Long keyboardId) {
        return store.values().stream()
                .filter(c -> Objects.equals(c.getKeyboardId(), keyboardId))
                .count();
    }

    @Override
    public void deleteById(Long id) {
        store.remove(id);
    }

    @Override
    public void deleteBySongId(Long songId) {
        store.values().removeIf(c -> Objects.equals(c.getSongId(), songId));
    }

    @Override
    public void deleteByKeyboardId(Long keyboardId) {
        store.values().removeIf(c -> Objects.equals(c.getKeyboardId(), keyboardId));
    }
}
