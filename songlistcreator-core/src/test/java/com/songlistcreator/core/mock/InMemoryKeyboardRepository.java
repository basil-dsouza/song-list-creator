package com.songlistcreator.core.mock;

import com.songlistcreator.core.domain.arranger.Keyboard;
import com.songlistcreator.core.domain.arranger.KeyboardRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public class InMemoryKeyboardRepository implements KeyboardRepository {

    private final ConcurrentHashMap<Long, Keyboard> store = new ConcurrentHashMap<>();
    private final AtomicLong idGenerator = new AtomicLong(1);

    @Override
    public Keyboard save(Keyboard keyboard) {
        if (keyboard.getId() == null) {
            keyboard.setId(idGenerator.getAndIncrement());
        }
        store.put(keyboard.getId(), keyboard);
        return keyboard;
    }

    @Override
    public Optional<Keyboard> findById(Long id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public Optional<Keyboard> findByModelIgnoreCase(String model) {
        if (model == null) {
            return Optional.empty();
        }
        return store.values().stream()
                .filter(kb -> kb.getModel() != null && kb.getModel().equalsIgnoreCase(model.trim()))
                .findFirst();
    }

    @Override
    public List<Keyboard> findAll() {
        return new ArrayList<>(store.values());
    }

    @Override
    public void deleteById(Long id) {
        store.remove(id);
    }

    public void clear() {
        store.clear();
        idGenerator.set(1);
    }
}
