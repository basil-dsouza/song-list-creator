package com.songlistcreator.core.domain.arranger;

import java.util.List;
import java.util.Optional;

public interface VoiceRepository {
    Voice save(Voice voice);

    List<Voice> saveAll(List<Voice> voices);

    Optional<Voice> findById(Long id);

    List<Voice> findByKeyboardId(Long keyboardId);

    void deleteById(Long id);

    void deleteByKeyboardId(Long keyboardId);
}
