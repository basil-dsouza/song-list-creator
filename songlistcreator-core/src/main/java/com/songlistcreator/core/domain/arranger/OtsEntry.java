package com.songlistcreator.core.domain.arranger;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OtsEntry {
    private int slot;
    private String part;
    private Long voiceId;
    private String voiceName;
}
