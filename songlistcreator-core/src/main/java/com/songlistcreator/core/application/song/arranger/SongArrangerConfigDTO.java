package com.songlistcreator.core.application.song.arranger;

import com.songlistcreator.core.domain.arranger.KeyboardStyle;
import com.songlistcreator.core.domain.song.SongArrangerConfig;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SongArrangerConfigDTO {
    private SongArrangerConfig config;
    private String keyboardModel;
    private String keyboardManufacturer;
    private String keyboardSeries;
    private KeyboardStyle style;
    private List<ResolvedConfigVoice> voices;
}
