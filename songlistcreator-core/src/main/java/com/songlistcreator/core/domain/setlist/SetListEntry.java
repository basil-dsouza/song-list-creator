package com.songlistcreator.core.domain.setlist;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SetListEntry {
    private Long songId;
    private int transposition; // Semitones offset (e.g., +2, -1)
    private Long arrangerConfigId; // null = Auto, -1L = None, >0 = explicit config ID

    public SetListEntry(Long songId, int transposition) {
        this(songId, transposition, null);
    }
}
