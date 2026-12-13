package com.songlistcreator.core.domain.arranger;

import java.util.List;
import java.util.Optional;

public interface KeyboardStyleRepository {
    KeyboardStyle save(KeyboardStyle style);

    List<KeyboardStyle> saveAll(List<KeyboardStyle> styles);

    Optional<KeyboardStyle> findById(Long id);

    List<KeyboardStyle> findByKeyboardId(Long keyboardId);

    void deleteById(Long id);

    void deleteByKeyboardId(Long keyboardId);
}
