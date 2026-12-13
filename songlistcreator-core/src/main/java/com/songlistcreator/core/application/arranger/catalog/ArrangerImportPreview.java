package com.songlistcreator.core.application.arranger.catalog;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ArrangerImportPreview {
    private String keyboardAction; // "CREATE" or "UPDATE"
    private Long keyboardId;
    private String keyboardModel;
    private int voicesToCreate;
    private int voicesToUpdate;
    private int stylesToCreate;
    private int stylesToUpdate;
    @Builder.Default
    private List<String> warnings = new ArrayList<>();
    @Builder.Default
    private List<String> errors = new ArrayList<>();

    public boolean isValid() {
        return errors == null || errors.isEmpty();
    }
}
