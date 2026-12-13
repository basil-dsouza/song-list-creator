package com.songlistcreator.appengine.repository;

import com.songlistcreator.core.domain.arranger.KeyboardStyle;
import com.songlistcreator.core.domain.arranger.KeyboardStyleRepository;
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
public class InMemoryKeyboardStyleRepository implements KeyboardStyleRepository {

    private final Map<Long, KeyboardStyle> store = new ConcurrentHashMap<>();
    private final AtomicLong idGenerator = new AtomicLong(1);

    @Override
    public KeyboardStyle save(KeyboardStyle style) {
        if (style.getId() == null) {
            style.setId(idGenerator.getAndIncrement());
        }
        store.put(style.getId(), style);
        return style;
    }

    @Override
    public List<KeyboardStyle> saveAll(List<KeyboardStyle> styles) {
        if (styles == null) {
            return List.of();
        }
        return styles.stream().map(this::save).collect(Collectors.toList());
    }

    @Override
    public Optional<KeyboardStyle> findById(Long id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public List<KeyboardStyle> findByKeyboardId(Long keyboardId) {
        return store.values().stream()
                .filter(s -> Objects.equals(s.getKeyboardId(), keyboardId))
                .collect(Collectors.toList());
    }

    @Override
    public void deleteById(Long id) {
        store.remove(id);
    }

    @Override
    public void deleteByKeyboardId(Long keyboardId) {
        store.values().removeIf(s -> Objects.equals(s.getKeyboardId(), keyboardId));
    }
}
