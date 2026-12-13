package com.songlistcreator.appengine.repository;

import com.songlistcreator.appengine.domain.KeyboardRecord;
import com.songlistcreator.core.domain.arranger.Keyboard;
import com.songlistcreator.core.domain.arranger.KeyboardRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
@Profile("!local")
public class AppEngineKeyboardRepository implements KeyboardRepository {

    private final KeyboardRecordRepository keyboardRecordRepository;

    @Override
    public Keyboard save(Keyboard keyboard) {
        KeyboardRecord entity = KeyboardRecord.fromDomain(keyboard);
        return keyboardRecordRepository.save(entity).toDomain();
    }

    @Override
    public Optional<Keyboard> findById(Long id) {
        return keyboardRecordRepository.findById(id).map(KeyboardRecord::toDomain);
    }

    @Override
    public Optional<Keyboard> findByModelIgnoreCase(String model) {
        if (model == null) {
            return Optional.empty();
        }
        String trimmed = model.trim();
        for (KeyboardRecord record : keyboardRecordRepository.findAll()) {
            if (record.getModel() != null && record.getModel().trim().equalsIgnoreCase(trimmed)) {
                return Optional.of(record.toDomain());
            }
        }
        return Optional.empty();
    }

    @Override
    public List<Keyboard> findAll() {
        List<Keyboard> result = new ArrayList<>();
        keyboardRecordRepository.findAll().forEach(record -> result.add(record.toDomain()));
        return result;
    }

    @Override
    public void deleteById(Long id) {
        keyboardRecordRepository.deleteById(id);
    }
}
