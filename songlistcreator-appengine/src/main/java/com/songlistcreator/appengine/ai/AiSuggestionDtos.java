package com.songlistcreator.appengine.ai;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class AiSuggestionDtos {

    private AiSuggestionDtos() {
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PromptRequest {
        private String mode; // METADATA, TAG_CLEANUP, ARRANGER_CONFIG
        private List<Long> songIds;
        private String lyricsMode; // SUMMARY, SNIPPET, FULL

        // Metadata options
        private List<String> fields;
        private Boolean onlyIfEmpty;
        private Map<String, Boolean> fieldOnlyIfEmpty;

        // Tag cleanup options
        private Boolean includeTaxonomyCleanup;
        private Boolean includeSongSuggestions;
        private Boolean suggestRemovals;
        private Boolean onlySongsWithoutTags;

        // Arranger config options
        private Long keyboardId;
        private Boolean onlySongsWithoutConfig;
        private String stylePool; // ALL, FAVORITES, MATCH_TIME_SIG, CATEGORIES
        private List<String> styleCategories;
        private String voicePool; // OTS_ONLY, FAVORITES, CATEGORIES, ALL
        private List<String> voiceCategories;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PromptResponse {
        private String mode;
        private String prompt;
        private int songCount;
        private int skippedSongCount;
        private int styleCount;
        private int voiceCount;
        private int estimatedTokens;
        @Builder.Default
        private List<String> warnings = new ArrayList<>();
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ApplyMetadataRequest {
        private Boolean onlyIfEmpty;
        @Builder.Default
        private Map<String, Boolean> fieldOnlyIfEmpty = new HashMap<>();
        @Builder.Default
        private List<MetadataItem> items = new ArrayList<>();
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MetadataItem {
        private Long songId;
        private MetadataFields fields;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MetadataFields {
        private String artist;
        private String genre;
        private String key;
        private String timeSignature;
        private String tempo;
        private List<String> tags;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ApplyTagsRequest {
        @Builder.Default
        private List<TaxonomyAction> taxonomyActions = new ArrayList<>();
        @Builder.Default
        private List<SongTagChange> songTagChanges = new ArrayList<>();
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TaxonomyAction {
        private String action; // rename, merge, delete
        private String from;
        private String to;
        private List<String> sources;
        private String target;
        private String tag;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SongTagChange {
        private Long songId;
        private List<String> addTags;
        private List<String> removeTags;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ApplyArrangerConfigsRequest {
        private Long keyboardId;
        private Boolean skipExisting;
        @Builder.Default
        private List<ArrangerConfigItem> items = new ArrayList<>();
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ArrangerConfigItem {
        private Long songId;
        private String label;
        private Long keyboardStyleId;
        private String styleName;
        private Integer otsSlot;
        private List<VoiceSuggestion> voices;
        private String tempo;
        private String notes;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class VoiceSuggestion {
        private String part;
        private Long voiceId;
        private String voiceName;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ApplyResult {
        private int updated;
        private int created;
        private int skipped;
        @Builder.Default
        private List<String> errors = new ArrayList<>();
        @Builder.Default
        private List<String> details = new ArrayList<>();
    }
}
