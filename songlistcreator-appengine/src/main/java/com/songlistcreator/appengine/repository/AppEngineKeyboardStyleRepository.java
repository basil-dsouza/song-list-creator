package com.songlistcreator.appengine.repository;

import com.songlistcreator.appengine.domain.KeyboardStyleRecord;
import com.songlistcreator.core.domain.arranger.KeyboardStyle;
import com.songlistcreator.core.domain.arranger.KeyboardStyleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Repository
@RequiredArgsConstructor
@Profile("!local")
public class AppEngineKeyboardStyleRepository implements KeyboardStyleRepository {

    private static final int BATCH_SIZE = 400;

    private final KeyboardStyleRecordRepository styleRecordRepository;

    @Override
    public KeyboardStyle save(KeyboardStyle style) {
        KeyboardStyleRecord entity = KeyboardStyleRecord.fromDomain(style);
        return styleRecordRepository.save(entity).toDomain();
    }

    @Override
    public List<KeyboardStyle> saveAll(List<KeyboardStyle> styles) {
        if (styles == null || styles.isEmpty()) {
            return List.of();
        }
        List<KeyboardStyleRecord> records = styles.stream()
                .map(KeyboardStyleRecord::fromDomain)
                .collect(Collectors.toList());
        List<KeyboardStyle> saved = new ArrayList<>(records.size());
        for (int i = 0; i < records.size(); i += BATCH_SIZE) {
            List<KeyboardStyleRecord> chunk = records.subList(i, Math.min(i + BATCH_SIZE, records.size()));
            styleRecordRepository.saveAll(chunk).forEach(r -> saved.add(r.toDomain()));
        }
        return saved;
    }

    @Override
    public Optional<KeyboardStyle> findById(Long id) {
        return styleRecordRepository.findById(id).map(KeyboardStyleRecord::toDomain);
    }

    @Override
    public List<KeyboardStyle> findByKeyboardId(Long keyboardId) {
        return styleRecordRepository.findByKeyboardId(keyboardId).stream()
                .map(KeyboardStyleRecord::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public void deleteById(Long id) {
        styleRecordRepository.deleteById(id);
    }

    @Override
    public void deleteByKeyboardId(Long keyboardId) {
        List<KeyboardStyleRecord> existing = styleRecordRepository.findByKeyboardId(keyboardId);
        for (int i = 0; i < existing.size(); i += BATCH_SIZE) {
            List<KeyboardStyleRecord> chunk = existing.subList(i, Math.min(i + BATCH_SIZE, existing.size()));
            styleRecordRepository.deleteAll(chunk);
        }
    }
}
