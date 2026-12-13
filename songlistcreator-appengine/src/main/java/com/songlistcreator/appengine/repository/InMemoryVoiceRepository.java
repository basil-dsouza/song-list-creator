package com.songlistcreator.appengine.repository;

import com.songlistcreator.core.domain.arranger.Voice;
import com.songlistcreator.core.domain.arranger.VoiceRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

@Repository
@Profile("local")
public class InMemoryVoiceRepository implements VoiceRepository {

    private final Map<Long, Voice> store = new ConcurrentHashMap<>();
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
}
