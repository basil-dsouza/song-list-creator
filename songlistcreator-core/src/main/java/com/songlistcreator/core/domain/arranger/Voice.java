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
public class Voice {
    private Long id;
    private Long keyboardId;
    private Integer slotNumber;
    private String bankCategory;
    private Integer bankPage;
    private String name;
    private String voiceType;
    private List<String> tags;
    private String notes;
    private boolean favorite;
}
