package com.songlistcreator.appengine.repository;

import com.songlistcreator.appengine.domain.SongArrangerConfigRecord;
import com.songlistcreator.core.domain.song.SongArrangerConfig;
import com.songlistcreator.core.domain.song.SongArrangerConfigRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.stream.Collectors;

@Repository
@RequiredArgsConstructor
@Profile("!local")
public class AppEngineSongArrangerConfigRepository implements SongArrangerConfigRepository {

    private static final int BATCH_SIZE = 400;

    private final SongArrangerConfigRecordRepository recordRepository;

    @Override
    public SongArrangerConfig save(SongArrangerConfig config) {
        return recordRepository.save(SongArrangerConfigRecord.fromDomain(config)).toDomain();
    }

    @Override
    public List<SongArrangerConfig> saveAll(List<SongArrangerConfig> configs) {
        if (configs == null || configs.isEmpty()) {
            return List.of();
        }
        List<SongArrangerConfigRecord> records = configs.stream()
                .map(SongArrangerConfigRecord::fromDomain)
                .collect(Collectors.toList());
        List<SongArrangerConfig> saved = new ArrayList<>(records.size());
        for (int i = 0; i < records.size(); i += BATCH_SIZE) {
            List<SongArrangerConfigRecord> chunk = records.subList(i, Math.min(i + BATCH_SIZE, records.size()));
            recordRepository.saveAll(chunk).forEach(r -> saved.add(r.toDomain()));
        }
        return saved;
    }

    @Override
    public Optional<SongArrangerConfig> findById(Long id) {
        return recordRepository.findById(id).map(SongArrangerConfigRecord::toDomain);
    }

    @Override
    public List<SongArrangerConfig> findByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        List<SongArrangerConfig> result = new ArrayList<>();
        recordRepository.findAllById(ids).forEach(r -> result.add(r.toDomain()));
        return result;
    }

    @Override
    public List<SongArrangerConfig> findBySongId(Long songId) {
        return recordRepository.findBySongId(songId).stream()
                .map(SongArrangerConfigRecord::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<SongArrangerConfig> findBySongIds(List<Long> songIds) {
        if (songIds == null || songIds.isEmpty()) {
            return List.of();
        }
        List<SongArrangerConfig> result = new ArrayList<>();
        for (Long songId : new LinkedHashSet<>(songIds)) {
            result.addAll(findBySongId(songId));
        }
        return result;
    }

    @Override
    public List<SongArrangerConfig> findByKeyboardId(Long keyboardId) {
        return recordRepository.findByKeyboardId(keyboardId).stream()
                .map(SongArrangerConfigRecord::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public long countByKeyboardId(Long keyboardId) {
        return recordRepository.findByKeyboardId(keyboardId).size();
    }

    @Override
    public void deleteById(Long id) {
        recordRepository.deleteById(id);
    }

    @Override
    public void deleteBySongId(Long songId) {
        List<SongArrangerConfigRecord> existing = recordRepository.findBySongId(songId);
        for (int i = 0; i < existing.size(); i += BATCH_SIZE) {
            recordRepository.deleteAll(existing.subList(i, Math.min(i + BATCH_SIZE, existing.size())));
        }
    }

    @Override
    public void deleteByKeyboardId(Long keyboardId) {
        List<SongArrangerConfigRecord> existing = recordRepository.findByKeyboardId(keyboardId);
        for (int i = 0; i < existing.size(); i += BATCH_SIZE) {
            recordRepository.deleteAll(existing.subList(i, Math.min(i + BATCH_SIZE, existing.size())));
        }
    }
}
