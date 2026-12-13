package com.songlistcreator.core.application.arranger.catalog;

import com.songlistcreator.core.domain.arranger.Keyboard;
import com.songlistcreator.core.domain.arranger.KeyboardStyle;
import com.songlistcreator.core.domain.arranger.Voice;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ArrangerCatalogPayload {
    private Keyboard keyboard;
    private List<Voice> voices;
    private List<KeyboardStyle> styles;
}
