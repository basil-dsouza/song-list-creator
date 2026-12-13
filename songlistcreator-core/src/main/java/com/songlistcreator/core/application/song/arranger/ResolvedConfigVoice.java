package com.songlistcreator.core.application.song.arranger;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResolvedConfigVoice {
    private String part;
    private Long voiceId;
    private String voiceName;
    private Integer slotNumber;
    private String bankCategory;
    private Integer bankPage;
    private String voiceType;
}
