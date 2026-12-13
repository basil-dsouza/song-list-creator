package com.songlistcreator.core.application.arranger.keyboard.list;

import com.songlistcreator.core.domain.arranger.Keyboard;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class KeyboardSummaryDTO {
    private Keyboard keyboard;
    private int styleCount;
    private int voiceCount;
    private long songConfigCount;
}
