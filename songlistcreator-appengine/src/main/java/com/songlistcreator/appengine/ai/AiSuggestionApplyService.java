package com.songlistcreator.appengine.ai;

import com.songlistcreator.appengine.ai.AiSuggestionDtos.*;
import com.songlistcreator.core.application.arranger.keyboard.KeyboardCapabilitiesValidator;
import com.songlistcreator.core.application.arranger.keyboard.get.KeyboardProvider;
import com.songlistcreator.core.domain.arranger.Keyboard;
import com.songlistcreator.core.application.arranger.style.list.KeyboardStylesProvider;
import com.songlistcreator.core.application.arranger.voice.list.VoicesProvider;
import com.songlistcreator.core.application.song.arranger.SongArrangerConfigCreator;
import com.songlistcreator.core.application.song.get.SongProvider;
import com.songlistcreator.core.application.song.tags.SongTagDeleter;
import com.songlistcreator.core.application.song.tags.SongTagNormalizer;
import com.songlistcreator.core.application.song.tags.SongTagRenamer;
import com.songlistcreator.core.application.song.update.SongUpdater;
import com.songlistcreator.core.domain.arranger.KeyboardStyle;
import com.songlistcreator.core.domain.arranger.Voice;
import com.songlistcreator.core.domain.song.ConfigVoice;
import com.songlistcreator.core.domain.song.Song;
import com.songlistcreator.core.domain.song.SongArrangerConfig;
import com.songlistcreator.core.domain.song.SongArrangerConfigRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AiSuggestionApplyService {

    static final String DEFAULT_USER_ID = "default-user";

    private final SongProvider songProvider;
    private final SongUpdater songUpdater;
    private final SongTagRenamer songTagRenamer;
    private final SongTagDeleter songTagDeleter;
    private final KeyboardProvider keyboardProvider;
    private final KeyboardStylesProvider stylesProvider;
    private final VoicesProvider voicesProvider;
    private final SongArrangerConfigRepository songArrangerConfigRepository;
    private final SongArrangerConfigCreator songArrangerConfigCreator;

    public ApplyResult applyMetadata(ApplyMetadataRequest request, String actorEmail) {
        ApplyResult result = ApplyResult.builder().build();
        if (request == null || request.getItems() == null || request.getItems().isEmpty()) {
            return result;
        }

        boolean defaultOnlyIfEmpty = request.getOnlyIfEmpty() == null || request.getOnlyIfEmpty();
        Map<String, Boolean> fieldOverrides = request.getFieldOnlyIfEmpty() != null
                ? request.getFieldOnlyIfEmpty()
                : Collections.emptyMap();

        for (MetadataItem item : request.getItems()) {
            if (item == null || item.getSongId() == null || item.getFields() == null) {
                result.setSkipped(result.getSkipped() + 1);
                continue;
            }

            Optional<Song> opt = songProvider.getSong(item.getSongId())
                    .filter(s -> DEFAULT_USER_ID.equals(s.getUserId()));
            if (opt.isEmpty()) {
                result.getErrors().add("Song not found: " + item.getSongId());
                continue;
            }

            Song existing = opt.get();
            Song copy = copySong(existing);
            MetadataFields f = item.getFields();
            List<String> changedFields = new ArrayList<>();

            if (shouldUpdateString(existing.getArtist(), f.getArtist(), "artist", defaultOnlyIfEmpty, fieldOverrides)) {
                copy.setArtist(f.getArtist().trim());
                changedFields.add("artist");
            }
            if (shouldUpdateString(existing.getGenre(), f.getGenre(), "genre", defaultOnlyIfEmpty, fieldOverrides)) {
                copy.setGenre(f.getGenre().trim());
                changedFields.add("genre");
            }
            if (shouldUpdateString(existing.getKey(), f.getKey(), "key", defaultOnlyIfEmpty, fieldOverrides)) {
                copy.setKey(f.getKey().trim());
                changedFields.add("key");
            }
            if (shouldUpdateString(existing.getTimeSignature(), f.getTimeSignature(), "timeSignature", defaultOnlyIfEmpty, fieldOverrides)) {
                copy.setTimeSignature(f.getTimeSignature().trim());
                changedFields.add("timeSignature");
            }
            if (shouldUpdateString(existing.getTempo(), f.getTempo(), "tempo", defaultOnlyIfEmpty, fieldOverrides)) {
                copy.setTempo(f.getTempo().trim());
                changedFields.add("tempo");
            }

            if (f.getTags() != null && !f.getTags().isEmpty()) {
                boolean onlyEmpty = fieldOverrides.getOrDefault("tags", defaultOnlyIfEmpty);
                boolean existingEmpty = existing.getTags() == null
                        || existing.getTags().stream().allMatch(AiSuggestionApplyService::isBlank);
                if (!onlyEmpty || existingEmpty) {
                    List<String> cleaned = f.getTags().stream()
                            .map(SongTagNormalizer::normalizeSingle)
                            .filter(Objects::nonNull)
                            .distinct()
                            .toList();
                    if (!cleaned.isEmpty() && !cleaned.equals(safeTagList(existing.getTags()))) {
                        copy.setTags(new ArrayList<>(cleaned));
                        changedFields.add("tags");
                    }
                }
            }

            if (changedFields.isEmpty()) {
                result.setSkipped(result.getSkipped() + 1);
                continue;
            }

            songUpdater.updateSong(existing.getId(), copy, DEFAULT_USER_ID, actorEmail);
            result.setUpdated(result.getUpdated() + 1);
            result.getDetails().add("Updated \"" + existing.getTitle() + "\": " + String.join(", ", changedFields));
        }

        return result;
    }

    public ApplyResult applyTags(ApplyTagsRequest request, String actorEmail) {
        ApplyResult result = ApplyResult.builder().build();
        if (request == null) {
            return result;
        }

        if (request.getTaxonomyActions() != null) {
            for (TaxonomyAction action : request.getTaxonomyActions()) {
                if (action == null || isBlank(action.getAction())) {
                    result.setSkipped(result.getSkipped() + 1);
                    continue;
                }
                String op = action.getAction().trim().toLowerCase(Locale.ROOT);
                try {
                    switch (op) {
                        case "rename" -> {
                            int count = songTagRenamer.renameTag(DEFAULT_USER_ID, action.getFrom(), action.getTo());
                            if (count > 0) {
                                result.setUpdated(result.getUpdated() + count);
                                result.getDetails().add("Renamed tag \"" + action.getFrom() + "\" -> \"" + action.getTo() + "\" (" + count + " songs)");
                            } else {
                                result.setSkipped(result.getSkipped() + 1);
                            }
                        }
                        case "merge" -> {
                            if (isBlank(action.getTarget()) || action.getSources() == null || action.getSources().isEmpty()) {
                                result.getErrors().add("Invalid merge action: target and sources are required.");
                                continue;
                            }
                            int total = 0;
                            String target = action.getTarget().trim();
                            for (String source : action.getSources()) {
                                if (isBlank(source) || source.trim().equals(target)) {
                                    continue;
                                }
                                total += songTagRenamer.renameTag(DEFAULT_USER_ID, source.trim(), target);
                            }
                            if (total > 0) {
                                result.setUpdated(result.getUpdated() + total);
                                result.getDetails().add("Merged " + action.getSources() + " -> \"" + target + "\" (" + total + " updates)");
                            } else {
                                result.setSkipped(result.getSkipped() + 1);
                            }
                        }
                        case "delete" -> {
                            int count = songTagDeleter.deleteTag(DEFAULT_USER_ID, action.getTag());
                            if (count > 0) {
                                result.setUpdated(result.getUpdated() + count);
                                result.getDetails().add("Deleted tag \"" + action.getTag() + "\" (" + count + " songs)");
                            } else {
                                result.setSkipped(result.getSkipped() + 1);
                            }
                        }
                        default -> result.getErrors().add("Unknown taxonomy action: " + action.getAction());
                    }
                } catch (IllegalArgumentException e) {
                    result.getErrors().add("Tag action '" + op + "' failed: " + e.getMessage());
                }
            }
        }

        if (request.getSongTagChanges() != null) {
            for (SongTagChange change : request.getSongTagChanges()) {
                if (change == null || change.getSongId() == null) {
                    result.setSkipped(result.getSkipped() + 1);
                    continue;
                }
                Optional<Song> opt = songProvider.getSong(change.getSongId())
                        .filter(s -> DEFAULT_USER_ID.equals(s.getUserId()));
                if (opt.isEmpty()) {
                    result.getErrors().add("Song not found: " + change.getSongId());
                    continue;
                }

                Song existing = opt.get();
                List<String> original = safeTagList(existing.getTags());
                List<String> next = new ArrayList<>(original);

                Set<String> removeLower = change.getRemoveTags() == null
                        ? Set.of()
                        : change.getRemoveTags().stream()
                                .filter(t -> !isBlank(t))
                                .map(t -> t.trim().toLowerCase(Locale.ROOT))
                                .collect(Collectors.toSet());

                if (!removeLower.isEmpty()) {
                    next.removeIf(t -> removeLower.contains(t.trim().toLowerCase(Locale.ROOT)));
                }

                if (change.getAddTags() != null) {
                    Set<String> existingLower = next.stream()
                            .map(t -> t.trim().toLowerCase(Locale.ROOT))
                            .collect(Collectors.toSet());
                    for (String rawAdd : change.getAddTags()) {
                        String norm = SongTagNormalizer.normalizeSingle(rawAdd);
                        if (norm != null && existingLower.add(norm.toLowerCase(Locale.ROOT))) {
                            next.add(norm);
                        }
                    }
                }

                if (next.equals(original)) {
                    result.setSkipped(result.getSkipped() + 1);
                    continue;
                }

                Song copy = copySong(existing);
                copy.setTags(next);
                songUpdater.updateSong(existing.getId(), copy, DEFAULT_USER_ID, actorEmail);
                result.setUpdated(result.getUpdated() + 1);
                result.getDetails().add("Updated tags on \"" + existing.getTitle() + "\"");
            }
        }

        return result;
    }

    public ApplyResult applyArrangerConfigs(ApplyArrangerConfigsRequest request) {
        ApplyResult result = ApplyResult.builder().build();
        if (request == null || request.getKeyboardId() == null) {
            throw new IllegalArgumentException("keyboardId is required.");
        }
        Long keyboardId = request.getKeyboardId();
        Keyboard keyboard = keyboardProvider.getKeyboard(keyboardId)
                .orElseThrow(() -> new IllegalArgumentException("Keyboard not found: " + keyboardId));
        int maxOts = KeyboardCapabilitiesValidator.effectiveOtsCount(keyboard);
        if (request.getItems() == null || request.getItems().isEmpty()) {
            return result;
        }

        boolean skipExisting = request.getSkipExisting() == null || request.getSkipExisting();

        List<KeyboardStyle> styles = stylesProvider.listStyles(keyboardId);
        Map<Long, KeyboardStyle> stylesById = styles.stream()
                .filter(s -> s.getId() != null)
                .collect(Collectors.toMap(KeyboardStyle::getId, s -> s, (a, b) -> a));
        Map<String, List<KeyboardStyle>> stylesByLowerName = styles.stream()
                .filter(s -> !isBlank(s.getName()))
                .collect(Collectors.groupingBy(s -> s.getName().trim().toLowerCase(Locale.ROOT)));

        List<Voice> voices = voicesProvider.listVoices(keyboardId);
        Map<Long, Voice> voicesById = voices.stream()
                .filter(v -> v.getId() != null)
                .collect(Collectors.toMap(Voice::getId, v -> v, (a, b) -> a));
        Map<String, List<Voice>> voicesByLowerName = voices.stream()
                .filter(v -> !isBlank(v.getName()))
                .collect(Collectors.groupingBy(v -> v.getName().trim().toLowerCase(Locale.ROOT)));

        Set<Long> songsWithConfig = songArrangerConfigRepository.findByKeyboardId(keyboardId).stream()
                .map(SongArrangerConfig::getSongId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        for (ArrangerConfigItem item : request.getItems()) {
            if (item == null || item.getSongId() == null) {
                result.setSkipped(result.getSkipped() + 1);
                continue;
            }
            Long songId = item.getSongId();
            Optional<Song> songOpt = songProvider.getSong(songId);
            if (songOpt.isEmpty()) {
                result.getErrors().add("Song not found: " + songId);
                continue;
            }
            if (skipExisting && songsWithConfig.contains(songId)) {
                result.setSkipped(result.getSkipped() + 1);
                continue;
            }

            KeyboardStyle resolvedStyle = resolveStyle(item, stylesById, stylesByLowerName);
            if (resolvedStyle == null) {
                result.getErrors().add("Song " + songId + " (\"" + songOpt.get().getTitle()
                        + "\"): style not found on selected keyboard ("
                        + item.getKeyboardStyleId() + " / " + item.getStyleName() + ").");
                continue;
            }

            if (item.getOtsSlot() != null) {
                if (maxOts == 0) {
                    result.getErrors().add("Song " + songId + ": keyboard '" + keyboard.getModel()
                            + "' does not support OTS slots.");
                    continue;
                }
                if (item.getOtsSlot() < 1 || item.getOtsSlot() > maxOts) {
                    result.getErrors().add("Song " + songId + ": otsSlot must be between 1 and "
                            + maxOts + " for " + keyboard.getModel() + ".");
                    continue;
                }
            }

            List<ConfigVoice> resolvedVoices = new ArrayList<>();
            if (item.getVoices() != null) {
                for (VoiceSuggestion vs : item.getVoices()) {
                    if (vs == null) continue;
                    Voice matched = resolveVoice(vs, voicesById, voicesByLowerName);
                    if (matched != null) {
                        resolvedVoices.add(ConfigVoice.builder()
                                .part(trimToNull(vs.getPart()))
                                .voiceId(matched.getId())
                                .voiceName(matched.getName())
                                .build());
                    } else if (!isBlank(vs.getVoiceName())) {
                        resolvedVoices.add(ConfigVoice.builder()
                                .part(trimToNull(vs.getPart()))
                                .voiceId(null)
                                .voiceName(vs.getVoiceName().trim())
                                .build());
                        result.getDetails().add("Warning on song " + songId + ": custom/unmatched voice \""
                                + vs.getVoiceName().trim() + "\" kept by name only.");
                    }
                }
            }

            SongArrangerConfig config = SongArrangerConfig.builder()
                    .songId(songId)
                    .keyboardId(keyboardId)
                    .label(trimToNull(item.getLabel()))
                    .isDefault(false) // Creator sets true automatically when song has no sibling config for this keyboard
                    .keyboardStyleId(resolvedStyle.getId())
                    .otsSlot(item.getOtsSlot())
                    .voices(resolvedVoices)
                    .tempo(trimToNull(item.getTempo()))
                    .notes(trimToNull(item.getNotes()))
                    .build();

            try {
                songArrangerConfigCreator.createConfig(songId, config);
                songsWithConfig.add(songId);
                result.setCreated(result.getCreated() + 1);
                result.getDetails().add("Created config for \"" + songOpt.get().getTitle()
                        + "\" using style \"" + resolvedStyle.getName() + "\"");
            } catch (IllegalArgumentException e) {
                result.getErrors().add("Song " + songId + ": " + e.getMessage());
            }
        }

        return result;
    }

    private KeyboardStyle resolveStyle(
            ArrangerConfigItem item,
            Map<Long, KeyboardStyle> byId,
            Map<String, List<KeyboardStyle>> byLowerName) {
        if (item.getKeyboardStyleId() != null && byId.containsKey(item.getKeyboardStyleId())) {
            return byId.get(item.getKeyboardStyleId());
        }
        if (!isBlank(item.getStyleName())) {
            List<KeyboardStyle> matches = byLowerName.get(item.getStyleName().trim().toLowerCase(Locale.ROOT));
            if (matches != null && matches.size() == 1) {
                return matches.get(0);
            }
        }
        return null;
    }

    private Voice resolveVoice(
            VoiceSuggestion vs,
            Map<Long, Voice> byId,
            Map<String, List<Voice>> byLowerName) {
        if (vs.getVoiceId() != null && byId.containsKey(vs.getVoiceId())) {
            return byId.get(vs.getVoiceId());
        }
        if (!isBlank(vs.getVoiceName())) {
            List<Voice> matches = byLowerName.get(vs.getVoiceName().trim().toLowerCase(Locale.ROOT));
            if (matches != null && matches.size() == 1) {
                return matches.get(0);
            }
        }
        return null;
    }

    private static boolean shouldUpdateString(
            String existingVal,
            String suggestedVal,
            String fieldName,
            boolean defaultOnlyIfEmpty,
            Map<String, Boolean> overrides) {
        if (isBlank(suggestedVal)) {
            return false;
        }
        boolean onlyIfEmpty = overrides.getOrDefault(fieldName, defaultOnlyIfEmpty);
        if (onlyIfEmpty && !isBlank(existingVal)) {
            return false;
        }
        return !suggestedVal.trim().equals(existingVal == null ? "" : existingVal.trim());
    }

    private static Song copySong(Song s) {
        return Song.builder()
                .id(s.getId())
                .userId(s.getUserId())
                .title(s.getTitle())
                .artist(s.getArtist())
                .lyrics(s.getLyrics())
                .genre(s.getGenre())
                .key(s.getKey())
                .timeSignature(s.getTimeSignature())
                .tempo(s.getTempo())
                .rhythm(s.getRhythm())
                .referenceUrl(s.getReferenceUrl())
                .tags(s.getTags() == null ? null : new ArrayList<>(s.getTags()))
                .created(s.getCreated())
                .modified(s.getModified())
                .createdBy(s.getCreatedBy())
                .modifiedBy(s.getModifiedBy())
                .build();
    }

    private static List<String> safeTagList(List<String> tags) {
        if (tags == null) return List.of();
        return tags.stream()
                .filter(t -> !isBlank(t))
                .map(String::trim)
                .toList();
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private static String trimToNull(String value) {
        return isBlank(value) ? null : value.trim();
    }
}
