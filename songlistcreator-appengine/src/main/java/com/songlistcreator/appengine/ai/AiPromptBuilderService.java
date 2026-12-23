package com.songlistcreator.appengine.ai;

import com.songlistcreator.appengine.ai.AiSuggestionDtos.PromptRequest;
import com.songlistcreator.appengine.ai.AiSuggestionDtos.PromptResponse;
import com.songlistcreator.core.application.arranger.keyboard.KeyboardCapabilitiesValidator;
import com.songlistcreator.core.application.arranger.keyboard.get.KeyboardProvider;
import com.songlistcreator.core.application.arranger.style.list.KeyboardStylesProvider;
import com.songlistcreator.core.application.arranger.voice.list.VoicesProvider;
import com.songlistcreator.core.application.song.list.SongsProvider;
import com.songlistcreator.core.application.song.tags.SongTagsProvider;
import com.songlistcreator.core.application.song.tags.TagSummaryDTO;
import com.songlistcreator.core.domain.arranger.Keyboard;
import com.songlistcreator.core.domain.arranger.KeyboardStyle;
import com.songlistcreator.core.domain.arranger.OtsEntry;
import com.songlistcreator.core.domain.arranger.Voice;
import com.songlistcreator.core.domain.song.Song;
import com.songlistcreator.core.domain.song.SongArrangerConfig;
import com.songlistcreator.core.domain.song.SongArrangerConfigRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AiPromptBuilderService {

    static final String DEFAULT_USER_ID = "default-user";
    static final List<String> ALLOWED_METADATA_FIELDS = List.of(
            "artist", "genre", "key", "timeSignature", "tempo", "tags"
    );
    private static final Pattern CHORD_PATTERN = Pattern.compile("\\[([^\\]]+)\\]");

    private final SongsProvider songsProvider;
    private final SongTagsProvider songTagsProvider;
    private final KeyboardProvider keyboardProvider;
    private final KeyboardStylesProvider stylesProvider;
    private final VoicesProvider voicesProvider;
    private final SongArrangerConfigRepository songArrangerConfigRepository;

    public PromptResponse buildPrompt(PromptRequest request) {
        if (request == null || isBlank(request.getMode())) {
            throw new IllegalArgumentException("mode is required (METADATA, TAG_CLEANUP, or ARRANGER_CONFIG).");
        }

        String mode = request.getMode().trim().toUpperCase(Locale.ROOT);
        String lyricsMode = isBlank(request.getLyricsMode())
                ? "SUMMARY"
                : request.getLyricsMode().trim().toUpperCase(Locale.ROOT);

        return switch (mode) {
            case "METADATA" -> buildMetadataPrompt(request, lyricsMode);
            case "TAG_CLEANUP" -> buildTagCleanupPrompt(request, lyricsMode);
            case "ARRANGER_CONFIG" -> buildArrangerConfigPrompt(request, lyricsMode);
            default -> throw new IllegalArgumentException("Unsupported mode: " + request.getMode());
        };
    }

    private PromptResponse buildMetadataPrompt(PromptRequest request, String lyricsMode) {
        List<Song> selectedSongs = resolveSelectedSongs(request.getSongIds());
        if (selectedSongs.isEmpty()) {
            throw new IllegalArgumentException("Select at least one song for METADATA suggestions.");
        }

        List<String> requestedFields = new ArrayList<>();
        if (request.getFields() != null) {
            for (String f : request.getFields()) {
                if (f != null && ALLOWED_METADATA_FIELDS.contains(f.trim()) && !requestedFields.contains(f.trim())) {
                    requestedFields.add(f.trim());
                }
            }
        }
        if (requestedFields.isEmpty()) {
            throw new IllegalArgumentException("Select at least one metadata field to suggest.");
        }

        boolean defaultOnlyIfEmpty = request.getOnlyIfEmpty() == null || request.getOnlyIfEmpty();
        Map<String, Boolean> fieldOverrides = request.getFieldOnlyIfEmpty() != null
                ? request.getFieldOnlyIfEmpty()
                : Collections.emptyMap();

        List<String> warnings = new ArrayList<>();
        if (selectedSongs.size() > 20) {
            warnings.add("Selected " + selectedSongs.size() + " songs. Consider batches of 20 or fewer to prevent truncation.");
        }

        StringBuilder sb = new StringBuilder();
        sb.append("You are a music library metadata assistant for SongList Creator.\n");
        sb.append("Suggest accurate metadata for the songs below.\n\n");

        sb.append("## Rules\n");
        sb.append("- Return STRICT JSON ONLY matching the schema below (no prose, no markdown fences).\n");
        sb.append("- Only populate requested fields: ").append(String.join(", ", requestedFields)).append(".\n");
        sb.append("- Field overwrite rules:\n");
        for (String field : requestedFields) {
            boolean onlyEmpty = fieldOverrides.getOrDefault(field, defaultOnlyIfEmpty);
            sb.append("  - `").append(field).append("`: ")
                    .append(onlyEmpty
                            ? "ONLY IF EMPTY (omit or set null if the song already has a value)"
                            : "MAY SUGGEST/UPDATE even if a value already exists")
                    .append("\n");
        }
        if (requestedFields.contains("timeSignature")) {
            sb.append("- Prefer standard `timeSignature` values: `4/4`, `3/4`, `6/8`, `2/4`, `1/2`.\n");
        }
        if (requestedFields.contains("tempo")) {
            sb.append("- Format `tempo` concisely (e.g., `\"120 BPM\"`).\n");
        }
        if (requestedFields.contains("tags")) {
            List<TagSummaryDTO> tags = songTagsProvider.listTags(DEFAULT_USER_ID);
            if (!tags.isEmpty()) {
                sb.append("- Reuse existing canonical library tags whenever possible: ")
                        .append(tags.stream().map(TagSummaryDTO::getName).collect(Collectors.joining(", ")))
                        .append(".\n");
            }
        }
        sb.append("- Do NOT include legacy `rhythm`.\n");
        sb.append("- Keep `reason` brief (1 sentence).\n\n");

        sb.append("## Output JSON Schema\n");
        sb.append("{\n");
        sb.append("  \"version\": 1,\n");
        sb.append("  \"mode\": \"METADATA\",\n");
        sb.append("  \"suggestions\": [\n");
        sb.append("    {\n");
        sb.append("      \"songId\": 101,\n");
        sb.append("      \"fields\": {\n");
        sb.append("        \"artist\": \"Example Artist\",\n");
        sb.append("        \"genre\": \"Hymn\",\n");
        sb.append("        \"key\": \"G\",\n");
        sb.append("        \"timeSignature\": \"3/4\",\n");
        sb.append("        \"tempo\": \"82 BPM\",\n");
        sb.append("        \"tags\": [\"Hymn\", \"Classic\"]\n");
        sb.append("      },\n");
        sb.append("      \"reason\": \"Brief explanation\"\n");
        sb.append("    }\n");
        sb.append("  ]\n");
        sb.append("}\n\n");

        sb.append("## Songs (").append(selectedSongs.size()).append(")\n");
        for (Song song : selectedSongs) {
            appendSongBlock(sb, song, lyricsMode);
        }

        String prompt = sb.toString();
        return PromptResponse.builder()
                .mode("METADATA")
                .prompt(prompt)
                .songCount(selectedSongs.size())
                .skippedSongCount(0)
                .styleCount(0)
                .voiceCount(0)
                .estimatedTokens(estimateTokens(prompt))
                .warnings(warnings)
                .build();
    }

    private PromptResponse buildTagCleanupPrompt(PromptRequest request, String lyricsMode) {
        boolean includeTaxonomy = request.getIncludeTaxonomyCleanup() == null || request.getIncludeTaxonomyCleanup();
        boolean includeSongs = Boolean.TRUE.equals(request.getIncludeSongSuggestions());
        boolean suggestRemovals = Boolean.TRUE.equals(request.getSuggestRemovals());
        boolean onlyWithoutTags = Boolean.TRUE.equals(request.getOnlySongsWithoutTags());

        if (!includeTaxonomy && !includeSongs) {
            throw new IllegalArgumentException("Enable taxonomy cleanup and/or per-song tag suggestions.");
        }

        List<TagSummaryDTO> allTags = songTagsProvider.listTags(DEFAULT_USER_ID);
        List<Song> targetSongs = new ArrayList<>();
        int skippedSongs = 0;

        if (includeSongs) {
            List<Song> selected = resolveSelectedSongs(request.getSongIds());
            for (Song s : selected) {
                boolean hasTags = s.getTags() != null && s.getTags().stream().anyMatch(t -> !isBlank(t));
                if (onlyWithoutTags && hasTags) {
                    skippedSongs++;
                } else {
                    targetSongs.add(s);
                }
            }
            if (!includeTaxonomy && targetSongs.isEmpty()) {
                throw new IllegalArgumentException("No eligible songs selected for per-song tag suggestions.");
            }
        }

        List<String> warnings = new ArrayList<>();
        if (includeSongs && targetSongs.size() > 20) {
            warnings.add("Selected " + targetSongs.size() + " songs. Consider batches of 20 or fewer to prevent truncation.");
        }
        if (includeTaxonomy && allTags.isEmpty()) {
            warnings.add("The library currently has no tags to clean up.");
        }

        StringBuilder sb = new StringBuilder();
        sb.append("You are a music library taxonomy and tagging specialist for SongList Creator.\n\n");

        sb.append("## Rules\n");
        sb.append("- Return STRICT JSON ONLY matching the schema below (no prose, no markdown fences).\n");
        if (includeTaxonomy) {
            sb.append("- For `taxonomyActions`: suggest conservative, high-value `rename`, `merge`, and `delete` operations to eliminate typos, inconsistent casing, and duplicate synonyms.\n");
            sb.append("  - `rename`: fix casing/spelling (`{\"action\":\"rename\",\"from\":\"old\",\"to\":\"New\",\"reason\":\"...\"}`).\n");
            sb.append("  - `merge`: consolidate synonymous tags (`{\"action\":\"merge\",\"sources\":[\"A\",\"B\"],\"target\":\"Canonical\",\"reason\":\"...\"}`).\n");
            sb.append("  - `delete`: remove junk/test/meaningless tags (`{\"action\":\"delete\",\"tag\":\"misc-test\",\"reason\":\"...\"}`).\n");
        } else {
            sb.append("- Leave `taxonomyActions` as an empty array `[]`.\n");
        }
        if (includeSongs && !targetSongs.isEmpty()) {
            sb.append("- For `songTagChanges`: suggest concise, useful `addTags` per song, strongly preferring existing canonical tags (or target names from `taxonomyActions`).\n");
            if (suggestRemovals) {
                sb.append("- Suggest `removeTags` for redundant, incorrect, or replaced tags on each song.\n");
            } else {
                sb.append("- Leave `removeTags` as an empty array `[]`.\n");
            }
        } else {
            sb.append("- Leave `songTagChanges` as an empty array `[]`.\n");
        }
        sb.append("- Keep each `reason` brief (1 sentence).\n\n");

        sb.append("## Output JSON Schema\n");
        sb.append("{\n");
        sb.append("  \"version\": 1,\n");
        sb.append("  \"mode\": \"TAG_CLEANUP\",\n");
        sb.append("  \"taxonomyActions\": [\n");
        sb.append("    { \"action\": \"merge\", \"sources\": [\"praise & worship\", \"Worship Song\"], \"target\": \"Worship\", \"reason\": \"Consolidate phrasing\" },\n");
        sb.append("    { \"action\": \"rename\", \"from\": \"christams\", \"to\": \"Christmas\", \"reason\": \"Fix typo\" },\n");
        sb.append("    { \"action\": \"delete\", \"tag\": \"misc-test\", \"reason\": \"Unused test tag\" }\n");
        sb.append("  ],\n");
        sb.append("  \"songTagChanges\": [\n");
        sb.append("    {\n");
        sb.append("      \"songId\": 101,\n");
        sb.append("      \"addTags\": [\"Hymn\", \"Slow\"],\n");
        sb.append("      \"removeTags\": [],\n");
        sb.append("      \"reason\": \"Align with canonical tags\"\n");
        sb.append("    }\n");
        sb.append("  ]\n");
        sb.append("}\n\n");

        sb.append("## Existing Library Tags (").append(allTags.size()).append(")\n");
        if (allTags.isEmpty()) {
            sb.append("(none)\n");
        } else {
            for (TagSummaryDTO t : allTags) {
                sb.append("- ").append(t.getName()).append(" (").append(t.getCount()).append(" songs)\n");
            }
        }
        sb.append("\n");

        if (includeSongs && !targetSongs.isEmpty()) {
            sb.append("## Target Songs (").append(targetSongs.size()).append(")\n");
            for (Song song : targetSongs) {
                appendSongBlock(sb, song, lyricsMode);
            }
        }

        String prompt = sb.toString();
        return PromptResponse.builder()
                .mode("TAG_CLEANUP")
                .prompt(prompt)
                .songCount(targetSongs.size())
                .skippedSongCount(skippedSongs)
                .styleCount(0)
                .voiceCount(0)
                .estimatedTokens(estimateTokens(prompt))
                .warnings(warnings)
                .build();
    }

    private PromptResponse buildArrangerConfigPrompt(PromptRequest request, String lyricsMode) {
        if (request.getKeyboardId() == null) {
            throw new IllegalArgumentException("keyboardId is required for ARRANGER_CONFIG suggestions.");
        }
        Keyboard keyboard = keyboardProvider.getKeyboard(request.getKeyboardId())
                .orElseThrow(() -> new IllegalArgumentException("Keyboard not found: " + request.getKeyboardId()));

        List<Song> selected = resolveSelectedSongs(request.getSongIds());
        if (selected.isEmpty()) {
            throw new IllegalArgumentException("Select at least one song for ARRANGER_CONFIG suggestions.");
        }

        boolean onlyWithoutConfig = request.getOnlySongsWithoutConfig() == null || request.getOnlySongsWithoutConfig();
        Set<Long> songIdsWithConfig = songArrangerConfigRepository.findByKeyboardId(keyboard.getId()).stream()
                .map(SongArrangerConfig::getSongId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        List<Song> targetSongs = new ArrayList<>();
        int skippedSongs = 0;
        for (Song s : selected) {
            if (onlyWithoutConfig && songIdsWithConfig.contains(s.getId())) {
                skippedSongs++;
            } else {
                targetSongs.add(s);
            }
        }
        if (targetSongs.isEmpty()) {
            throw new IllegalArgumentException("All selected songs already have a config for this keyboard.");
        }

        List<String> warnings = new ArrayList<>();
        if (targetSongs.size() > 10) {
            warnings.add("Selected " + targetSongs.size() + " songs. Consider batches of 10 or fewer for arranger configs.");
        }

        String stylePool = isBlank(request.getStylePool()) ? "ALL" : request.getStylePool().trim().toUpperCase(Locale.ROOT);
        List<KeyboardStyle> allStyles = stylesProvider.listStyles(keyboard.getId());
        List<KeyboardStyle> filteredStyles = filterStyles(allStyles, stylePool, request.getStyleCategories(), targetSongs, warnings);

        String voicePool = isBlank(request.getVoicePool()) ? "OTS_ONLY" : request.getVoicePool().trim().toUpperCase(Locale.ROOT);
        List<Voice> allVoices = voicesProvider.listVoices(keyboard.getId());
        List<Voice> filteredVoices = filterVoices(allVoices, voicePool, request.getVoiceCategories());

        if (filteredStyles.isEmpty()) {
            warnings.add("No styles matched the selected Style Pool filter.");
        }

        int maxOts = KeyboardCapabilitiesValidator.effectiveOtsCount(keyboard);
        List<String> styleSections = keyboard.getStyleSections();
        List<String> voiceParts = keyboard.getVoiceParts();
        String exampleVoicePart = (voiceParts != null && !voiceParts.isEmpty()) ? voiceParts.get(0) : "R1";
        String exampleNotes;
        if (styleSections != null && styleSections.size() >= 2) {
            exampleNotes = "Start with " + styleSections.get(0) + ", switch to " + styleSections.get(1) + " on chorus";
        } else if (styleSections != null && styleSections.size() == 1) {
            exampleNotes = "Use " + styleSections.get(0) + " with dynamic playing";
        } else {
            exampleNotes = "Keep verse sparse, build intensity on chorus";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("You are an arranger keyboard specialist recommending styles, OTS slots, and voices on ")
                .append(nullToEmpty(keyboard.getManufacturer())).append(" ")
                .append(keyboard.getModel())
                .append(" (keyboardId: ").append(keyboard.getId()).append(").\n\n");

        sb.append("## Keyboard Capabilities & Constraints\n");
        if (maxOts == 0) {
            sb.append("- OTS Slots: NONE (0) — ALWAYS set `otsSlot` to `null`. Do NOT suggest any OTS slot.\n");
        } else if (maxOts == 1) {
            sb.append("- OTS Slots: 1 (ONLY slot 1 exists) — `otsSlot` must be `1` or `null`. NEVER suggest OTS 2, 3, or 4.\n");
        } else {
            sb.append("- OTS Slots: 1-").append(maxOts)
                    .append(" — `otsSlot` must be between 1 and ").append(maxOts).append(", or `null`.\n");
        }
        if (styleSections != null && !styleSections.isEmpty()) {
            sb.append("- Available Style Sections (ONLY these exist on this keyboard): ")
                    .append(String.join(", ", styleSections)).append("\n");
            sb.append("- STRICT: In `notes` and `reason`, ONLY reference style sections from the list above. ")
                    .append("NEVER suggest style sections not listed (e.g., do not suggest Main C, Main D, Intro 2/3, Ending 2/3, or Break unless listed above).\n");
        }
        if (voiceParts != null && !voiceParts.isEmpty()) {
            sb.append("- Supported Voice Parts (ONLY use these for `voices[].part`): ")
                    .append(String.join(", ", voiceParts)).append("\n");
            sb.append("- STRICT: Do NOT suggest unsupported voice parts (e.g., R3 if not listed above).\n");
        }
        sb.append("\n");

        sb.append("## Rules\n");
        sb.append("- Return STRICT JSON ONLY matching the schema below (no prose, no markdown fences).\n");
        sb.append("- Use ONLY exact `keyboardStyleId` (and `styleName`) values from the Styles catalog below.\n");
        if (maxOts == 0) {
            sb.append("- This keyboard has no OTS slots: set `otsSlot` to `null` and leave `voices` as `[]` unless recommending custom voices from the Voices catalog.\n");
        } else if ("OTS_ONLY".equals(voicePool)) {
            String rangeLabel = maxOts == 1 ? "1" : "1-" + maxOts;
            sb.append("- Prefer picking `otsSlot` (").append(rangeLabel)
                    .append(") from the selected style's built-in OTS entries, and leave `voices` as `[]`.\n");
        } else {
            String rangeLabel = maxOts == 1 ? "1" : "1-" + maxOts;
            sb.append("- You may pick `otsSlot` (").append(rangeLabel)
                    .append(") and/or custom `voices` using ONLY exact `voiceId` and `voiceName` values from the Voices catalog below.\n");
        }
        sb.append("- Provide a short practical `label` (e.g. \"Main Groove\", \"Slow Ballad\"), optional `tempo`, and short playing `notes`.\n");
        sb.append("- Keep `reason` brief (1 sentence).\n\n");

        sb.append("## Output JSON Schema\n");
        sb.append("{\n");
        sb.append("  \"version\": 1,\n");
        sb.append("  \"mode\": \"ARRANGER_CONFIG\",\n");
        sb.append("  \"keyboardId\": ").append(keyboard.getId()).append(",\n");
        sb.append("  \"suggestions\": [\n");
        sb.append("    {\n");
        sb.append("      \"songId\": 101,\n");
        sb.append("      \"label\": \"Slow 3/4 Hymn\",\n");
        sb.append("      \"keyboardStyleId\": 5630111222333444,\n");
        sb.append("      \"styleName\": \"Exact Style Name\",\n");
        sb.append("      \"otsSlot\": ").append(maxOts == 0 ? "null" : "1").append(",\n");
        sb.append("      \"voices\": [\n");
        sb.append("        { \"part\": \"").append(exampleVoicePart).append("\", \"voiceId\": 5634161670881280, \"voiceName\": \"Exact Voice Name\" }\n");
        sb.append("      ],\n");
        sb.append("      \"tempo\": \"82 BPM\",\n");
        sb.append("      \"notes\": \"").append(exampleNotes).append("\",\n");
        sb.append("      \"reason\": \"Matches 3/4 feel and slow tempo range\"\n");
        sb.append("    }\n");
        sb.append("  ]\n");
        sb.append("}\n\n");

        sb.append("## Styles Catalog (").append(filteredStyles.size()).append(")\n");
        sb.append("Format: id | name | genre/subGenre | timeSig | bpmMin-bpmMax (def defaultBpm) | feel | energyTags | OTS\n");
        for (KeyboardStyle st : filteredStyles) {
            sb.append(formatStyleLine(st)).append("\n");
        }
        sb.append("\n");

        if (!"OTS_ONLY".equals(voicePool)) {
            sb.append("## Voices Catalog (").append(filteredVoices.size()).append(")\n");
            sb.append("Format: id | name | bankCategory | voiceType | tags\n");
            for (Voice v : filteredVoices) {
                sb.append(formatVoiceLine(v)).append("\n");
            }
            sb.append("\n");
        }

        sb.append("## Target Songs (").append(targetSongs.size()).append(")\n");
        for (Song song : targetSongs) {
            appendSongBlock(sb, song, lyricsMode);
        }

        String prompt = sb.toString();
        return PromptResponse.builder()
                .mode("ARRANGER_CONFIG")
                .prompt(prompt)
                .songCount(targetSongs.size())
                .skippedSongCount(skippedSongs)
                .styleCount(filteredStyles.size())
                .voiceCount("OTS_ONLY".equals(voicePool) ? 0 : filteredVoices.size())
                .estimatedTokens(estimateTokens(prompt))
                .warnings(warnings)
                .build();
    }

    private List<KeyboardStyle> filterStyles(
            List<KeyboardStyle> allStyles,
            String stylePool,
            List<String> categories,
            List<Song> targetSongs,
            List<String> warnings) {
        return switch (stylePool) {
            case "FAVORITES" -> allStyles.stream().filter(KeyboardStyle::isFavorite).toList();
            case "MATCH_TIME_SIG" -> {
                Set<String> targetMeters = targetSongs.stream()
                        .map(Song::getTimeSignature)
                        .filter(ts -> !isBlank(ts))
                        .map(ts -> ts.trim().toLowerCase(Locale.ROOT))
                        .collect(Collectors.toSet());
                if (targetMeters.isEmpty()) {
                    warnings.add("None of the target songs have a time signature; included all styles instead.");
                    yield allStyles;
                }
                yield allStyles.stream()
                        .filter(st -> isBlank(st.getTimeSig())
                                || targetMeters.contains(st.getTimeSig().trim().toLowerCase(Locale.ROOT)))
                        .toList();
            }
            case "CATEGORIES" -> {
                Set<String> wanted = normalizeCategorySet(categories);
                if (wanted.isEmpty()) {
                    yield allStyles;
                }
                yield allStyles.stream()
                        .filter(st -> matchesAny(st.getBankCategory(), wanted) || matchesAny(st.getGenre(), wanted))
                        .toList();
            }
            default -> allStyles;
        };
    }

    private List<Voice> filterVoices(List<Voice> allVoices, String voicePool, List<String> categories) {
        return switch (voicePool) {
            case "OTS_ONLY" -> List.of();
            case "FAVORITES" -> allVoices.stream().filter(Voice::isFavorite).toList();
            case "CATEGORIES" -> {
                Set<String> wanted = normalizeCategorySet(categories);
                if (wanted.isEmpty()) {
                    yield allVoices;
                }
                yield allVoices.stream().filter(v -> matchesAny(v.getBankCategory(), wanted)).toList();
            }
            case "ALL" -> allVoices;
            default -> List.of();
        };
    }

    private String formatStyleLine(KeyboardStyle st) {
        String genrePart = isBlank(st.getSubGenre())
                ? nullToDash(st.getGenre())
                : nullToDash(st.getGenre()) + "/" + st.getSubGenre();
        String bpmRange = (st.getBpmMin() != null || st.getBpmMax() != null)
                ? (st.getBpmMin() != null ? st.getBpmMin() : "?") + "-" + (st.getBpmMax() != null ? st.getBpmMax() : "?")
                : "-";
        String bpmPart = st.getDefaultBpm() != null ? bpmRange + " (def " + st.getDefaultBpm() + ")" : bpmRange;
        String energy = (st.getEnergyTags() != null && !st.getEnergyTags().isEmpty())
                ? String.join(",", st.getEnergyTags())
                : "-";
        String ots = "-";
        if (st.getOtsEntries() != null && !st.getOtsEntries().isEmpty()) {
            ots = st.getOtsEntries().stream()
                    .sorted(Comparator.comparingInt(OtsEntry::getSlot))
                    .map(e -> e.getSlot() + (isBlank(e.getPart()) ? "" : "/" + e.getPart()) + ":" + e.getVoiceName())
                    .collect(Collectors.joining(", "));
        }
        return st.getId() + " | " + st.getName() + " | " + genrePart + " | " + nullToDash(st.getTimeSig())
                + " | " + bpmPart + " | " + nullToDash(st.getFeel()) + " | " + energy + " | OTS: " + ots;
    }

    private String formatVoiceLine(Voice v) {
        String tags = (v.getTags() != null && !v.getTags().isEmpty())
                ? String.join(",", v.getTags())
                : "-";
        return v.getId() + " | " + v.getName() + " | " + nullToDash(v.getBankCategory())
                + " | " + nullToDash(v.getVoiceType()) + " | " + tags;
    }

    private void appendSongBlock(StringBuilder sb, Song song, String lyricsMode) {
        sb.append("- songId: ").append(song.getId())
                .append(" | title: \"").append(nullToEmpty(song.getTitle())).append("\"")
                .append(" | artist: ").append(quoteOrEmpty(song.getArtist()))
                .append(" | genre: ").append(quoteOrEmpty(song.getGenre()))
                .append(" | key: ").append(quoteOrEmpty(song.getKey()))
                .append(" | timeSignature: ").append(quoteOrEmpty(song.getTimeSignature()))
                .append(" | tempo: ").append(quoteOrEmpty(song.getTempo()))
                .append(" | tags: ").append(song.getTags() == null ? "[]" : song.getTags())
                .append("\n");
        String ctx = formatLyricsContext(song, lyricsMode);
        if (!isBlank(ctx)) {
            if ("SUMMARY".equals(lyricsMode)) {
                sb.append("  ").append(ctx).append("\n");
            } else {
                sb.append("  lyrics:\n");
                for (String line : ctx.split("\n")) {
                    sb.append("    ").append(line).append("\n");
                }
            }
        }
    }

    String formatLyricsContext(Song song, String lyricsMode) {
        String lyrics = song.getLyrics();
        if (isBlank(lyrics)) {
            return "";
        }
        return switch (lyricsMode) {
            case "FULL" -> lyrics.trim();
            case "SNIPPET" -> Arrays.stream(lyrics.split("\r?\n"))
                    .filter(l -> !l.trim().isEmpty())
                    .limit(20)
                    .collect(Collectors.joining("\n"));
            default -> {
                LinkedHashSet<String> chords = new LinkedHashSet<>();
                Matcher m = CHORD_PATTERN.matcher(lyrics);
                while (m.find() && chords.size() < 25) {
                    String chord = m.group(1).trim();
                    if (!chord.isEmpty()) {
                        chords.add(chord);
                    }
                }
                yield chords.isEmpty() ? "" : "chords: " + String.join(", ", chords);
            }
        };
    }

    private List<Song> resolveSelectedSongs(List<Long> songIds) {
        if (songIds == null || songIds.isEmpty()) {
            return List.of();
        }
        Map<Long, Song> byId = songsProvider.listSongs(DEFAULT_USER_ID).stream()
                .filter(s -> s.getId() != null)
                .collect(Collectors.toMap(Song::getId, s -> s, (a, b) -> a));

        List<Song> ordered = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        for (Long id : songIds) {
            if (id != null && seen.add(id) && byId.containsKey(id)) {
                ordered.add(byId.get(id));
            }
        }
        return ordered;
    }

    private static Set<String> normalizeCategorySet(List<String> categories) {
        if (categories == null) return Set.of();
        return categories.stream()
                .filter(c -> !isBlank(c))
                .map(c -> c.trim().toLowerCase(Locale.ROOT))
                .collect(Collectors.toSet());
    }

    private static boolean matchesAny(String value, Set<String> lowerSet) {
        return !isBlank(value) && lowerSet.contains(value.trim().toLowerCase(Locale.ROOT));
    }

    private static int estimateTokens(String text) {
        return Math.max(1, text.length() / 4);
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    private static String nullToDash(String value) {
        return isBlank(value) ? "-" : value.trim();
    }

    private static String quoteOrEmpty(String value) {
        return isBlank(value) ? "(empty)" : "\"" + value.trim() + "\"";
    }
}
