package com.songlistcreator.core.domain.arranger;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class KeyboardStyle {
    private Long id;
    private Long keyboardId;
    private Integer slotNumber;
    private String bankCategory;
    private Integer bankPage;
    private String name;
    private String styleClass;
    private String genre;
    private String subGenre;
    private String timeSig;
    private String feel;
    private Integer defaultBpm;
    private Integer bpmMin;
    private Integer bpmMax;
    private List<String> energyTags;
    private String notes;
    private List<OtsEntry> otsEntries;
    private boolean favorite;
}
