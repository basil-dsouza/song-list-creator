package com.songlistcreator.core.mock;

import com.songlistcreator.core.domain.setlist.SetList;
import com.songlistcreator.core.domain.setlist.SetListRepository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

public class InMemorySetListRepository implements SetListRepository {

    private final ConcurrentHashMap<Long, SetList> store = new ConcurrentHashMap<>();
    private final AtomicLong idGenerator = new AtomicLong(1);

    @Override
    public SetList save(SetList setList) {
        if (setList.getId() == null) {
            setList.setId(idGenerator.getAndIncrement());
        }
        store.put(setList.getId(), setList);
        return setList;
    }

    @Override
    public List<SetList> saveAll(List<SetList> setLists) {
        if (setLists == null || setLists.isEmpty()) {
            return Collections.emptyList();
        }
        List<SetList> saved = new ArrayList<>(setLists.size());
        for (SetList setList : setLists) {
            saved.add(save(setList));
        }
        return saved;
    }

    @Override
    public Optional<SetList> findById(Long id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public void deleteById(Long id) {
        store.remove(id);
    }

    @Override
    public List<SetList> findByUserId(String userId) {
        return store.values().stream()
                .filter(s -> userId.equals(s.getUserId()))
                .collect(Collectors.toList());
    }

    @Override
    public List<SetList> findAll() {
        return new ArrayList<>(store.values());
    }
    
    public void clear() {
        store.clear();
    }
}
