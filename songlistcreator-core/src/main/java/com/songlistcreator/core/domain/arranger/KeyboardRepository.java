package com.songlistcreator.core.domain.arranger;

import java.util.List;
import java.util.Optional;

public interface KeyboardRepository {
    Keyboard save(Keyboard keyboard);

    Optional<Keyboard> findById(Long id);

    Optional<Keyboard> findByModelIgnoreCase(String model);

    List<Keyboard> findAll();

    void deleteById(Long id);
}
