package com.songlistcreator.core.mock;

import com.songlistcreator.core.domain.arranger.Voice;
import com.songlistcreator.core.domain.arranger.VoiceRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

public class InMemoryVoiceRepository implements VoiceRepository {

    private final ConcurrentHashMap<Long, Voice> store = new ConcurrentHashMap<>();
    private final AtomicLong idGenerator = new AtomicLong(1);

    @Override
    public Voice save(Voice voice) {
        if (voice.getId() == null) {
            voice.setId(idGenerator.getAndIncrement());
        }
        store.put(voice.getId(), voice);
        return voice;
    }

    @Override
    public List<Voice> saveAll(List<Voice> voices) {
        if (voices == null) {
            return List.of();
        }
        return voices.stream().map(this::save).collect(Collectors.toList());
    }

    @Override
    public Optional<Voice> findById(Long id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public List<Voice> findByKeyboardId(Long keyboardId) {
        return store.values().stream()
                .filter(v -> Objects.equals(v.getKeyboardId(), keyboardId))
                .collect(Collectors.toList());
    }

    @Override
    public void deleteById(Long id) {
        store.remove(id);
    }

    @Override
    public void deleteByKeyboardId(Long keyboardId) {
        store.values().removeIf(v -> Objects.equals(v.getKeyboardId(), keyboardId));
    }

    public void clear() {
        store.clear();
        idGenerator.set(1);
    }

    public List<Voice> findAll() {
        return new ArrayList<>(store.values());
    }
}
