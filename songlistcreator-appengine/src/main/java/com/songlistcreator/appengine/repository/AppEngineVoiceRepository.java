package com.songlistcreator.appengine.repository;

import com.songlistcreator.appengine.domain.VoiceRecord;
import com.songlistcreator.core.domain.arranger.Voice;
import com.songlistcreator.core.domain.arranger.VoiceRepository;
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
public class AppEngineVoiceRepository implements VoiceRepository {

    private static final int BATCH_SIZE = 400;

    private final VoiceRecordRepository voiceRecordRepository;

    @Override
    public Voice save(Voice voice) {
        VoiceRecord entity = VoiceRecord.fromDomain(voice);
        return voiceRecordRepository.save(entity).toDomain();
    }

    @Override
    public List<Voice> saveAll(List<Voice> voices) {
        if (voices == null || voices.isEmpty()) {
            return List.of();
        }
        List<VoiceRecord> records = voices.stream()
                .map(VoiceRecord::fromDomain)
                .collect(Collectors.toList());
        List<Voice> saved = new ArrayList<>(records.size());
        for (int i = 0; i < records.size(); i += BATCH_SIZE) {
            List<VoiceRecord> chunk = records.subList(i, Math.min(i + BATCH_SIZE, records.size()));
            voiceRecordRepository.saveAll(chunk).forEach(r -> saved.add(r.toDomain()));
        }
        return saved;
    }

    @Override
    public Optional<Voice> findById(Long id) {
        return voiceRecordRepository.findById(id).map(VoiceRecord::toDomain);
    }

    @Override
    public List<Voice> findByKeyboardId(Long keyboardId) {
        return voiceRecordRepository.findByKeyboardId(keyboardId).stream()
                .map(VoiceRecord::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public void deleteById(Long id) {
        voiceRecordRepository.deleteById(id);
    }

    @Override
    public void deleteByKeyboardId(Long keyboardId) {
        List<VoiceRecord> existing = voiceRecordRepository.findByKeyboardId(keyboardId);
        for (int i = 0; i < existing.size(); i += BATCH_SIZE) {
            List<VoiceRecord> chunk = existing.subList(i, Math.min(i + BATCH_SIZE, existing.size()));
            voiceRecordRepository.deleteAll(chunk);
        }
    }
}
