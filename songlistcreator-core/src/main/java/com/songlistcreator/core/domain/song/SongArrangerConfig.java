package com.songlistcreator.core.domain.song;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SongArrangerConfig {
    private Long id;
    private Long songId;
    private Long keyboardId;
    private String label;
    private boolean isDefault;
    private Long keyboardStyleId;
    private Integer otsSlot;
    private List<ConfigVoice> voices;
    private String tempo;
    private String registration;
    private String notes;
    private Date created;
    private Date modified;
}
