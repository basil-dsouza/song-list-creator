package com.songlistcreator.core.domain.song;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConfigVoice {
    private String part;
    private Long voiceId;
    private String voiceName;
}
