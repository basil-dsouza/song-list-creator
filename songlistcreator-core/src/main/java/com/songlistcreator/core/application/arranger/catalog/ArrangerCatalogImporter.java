package com.songlistcreator.core.application.arranger.catalog;

import com.songlistcreator.core.application.arranger.keyboard.KeyboardCapabilitiesValidator;
import com.songlistcreator.core.application.arranger.style.ArrangerStyleValidator;
import com.songlistcreator.core.application.common.UrlValidator;
import com.songlistcreator.core.domain.arranger.Keyboard;
import com.songlistcreator.core.domain.arranger.KeyboardRepository;
import com.songlistcreator.core.domain.arranger.KeyboardStyle;
import com.songlistcreator.core.domain.arranger.KeyboardStyleRepository;
import com.songlistcreator.core.domain.arranger.OtsEntry;
import com.songlistcreator.core.domain.arranger.Voice;
import com.songlistcreator.core.domain.arranger.VoiceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.*;

@Slf4j
@RequiredArgsConstructor
public class ArrangerCatalogImporter {
    public static final int MAX_VOICES = 2000;
    public static final int MAX_STYLES = 2000;

    private final KeyboardRepository keyboardRepository;
    private final KeyboardStyleRepository styleRepository;
    private final VoiceRepository voiceRepository;

    public ArrangerImportPreview preview(ArrangerCatalogPayload payload) {
        return buildPreview(payload).preview;
    }

    private PreviewContext buildPreview(ArrangerCatalogPayload payload) {
        List<String> errors = new ArrayList<>();
        List<String> warnings = new ArrayList<>();

        if (payload == null || payload.getKeyboard() == null || isBlank(payload.getKeyboard().getModel())) {
            errors.add("Keyboard object with a non-empty 'model' is required.");
            ArrangerImportPreview p = ArrangerImportPreview.builder()
                    .errors(errors)
                    .warnings(warnings)
                    .build();
            return new PreviewContext(p, null, Collections.emptyList(), Collections.emptyList());
        }

        String model = payload.getKeyboard().getModel().trim();
        try {
            UrlValidator.validateAndNormalize(payload.getKeyboard().getReferenceUrl());
        } catch (IllegalArgumentException e) {
            errors.add("keyboard.referenceUrl: " + e.getMessage());
        }
        try {
            KeyboardCapabilitiesValidator.validateOtsCount(payload.getKeyboard().getOtsCount());
        } catch (IllegalArgumentException e) {
            errors.add("keyboard.otsCount: " + e.getMessage());
        }
        Optional<Keyboard> existingKeyboardOpt = keyboardRepository.findByModelIgnoreCase(model);
        Keyboard existingKeyboard = existingKeyboardOpt.orElse(null);
        String keyboardAction = existingKeyboard != null ? "UPDATE" : "CREATE";
        Long existingKeyboardId = existingKeyboard != null ? existingKeyboard.getId() : null;

        List<Voice> existingVoices = existingKeyboardId != null
                ? voiceRepository.findByKeyboardId(existingKeyboardId)
                : Collections.emptyList();
        List<KeyboardStyle> existingStyles = existingKeyboardId != null
                ? styleRepository.findByKeyboardId(existingKeyboardId)
                : Collections.emptyList();

        Map<String, Voice> existingVoiceByKey = new HashMap<>();
        Set<String> availableVoiceNames = new HashSet<>();
        for (Voice v : existingVoices) {
            String key = naturalKey(v.getSlotNumber(), v.getBankCategory(), v.getName());
            if (key != null) {
                existingVoiceByKey.putIfAbsent(key, v);
            }
            if (!isBlank(v.getName())) {
                availableVoiceNames.add(v.getName().trim().toLowerCase(Locale.ROOT));
            }
        }

        int voicesToCreate = 0;
        int voicesToUpdate = 0;
        if (payload.getVoices() != null) {
            if (payload.getVoices().size() > MAX_VOICES) {
                errors.add("voices: exceeds maximum import limit of " + MAX_VOICES + ".");
            } else {
                Set<String> seenVoiceKeys = new HashSet<>();
                for (int i = 0; i < payload.getVoices().size(); i++) {
                    Voice voice = payload.getVoices().get(i);
                    String label = "voices[" + i + "]";
                    if (voice == null || isBlank(voice.getName()) || isBlank(voice.getBankCategory())) {
                        errors.add(label + ": 'name' and 'bankCategory' are required.");
                        continue;
                    }
                    if (voice.getSlotNumber() != null && voice.getSlotNumber() <= 0) {
                        errors.add(label + ": 'slotNumber' must be positive.");
                        continue;
                    }
                    String key = naturalKey(voice.getSlotNumber(), voice.getBankCategory(), voice.getName());
                    if (!seenVoiceKeys.add(key)) {
                        errors.add(label + " ('" + voice.getName().trim() + "'): duplicate natural key in upload (" + key + ").");
                        continue;
                    }
                    if (existingVoiceByKey.containsKey(key)) {
                        voicesToUpdate++;
                    } else {
                        voicesToCreate++;
                    }
                    availableVoiceNames.add(voice.getName().trim().toLowerCase(Locale.ROOT));
                }
            }
        }

        Map<String, KeyboardStyle> existingStyleByKey = new HashMap<>();
        for (KeyboardStyle s : existingStyles) {
            String key = naturalKey(s.getSlotNumber(), s.getBankCategory(), s.getName());
            if (key != null) {
                existingStyleByKey.putIfAbsent(key, s);
            }
        }

        int stylesToCreate = 0;
        int stylesToUpdate = 0;
        if (payload.getStyles() != null) {
            if (payload.getStyles().size() > MAX_STYLES) {
                errors.add("styles: exceeds maximum import limit of " + MAX_STYLES + ".");
            } else {
                Set<String> seenStyleKeys = new HashSet<>();
                for (int i = 0; i < payload.getStyles().size(); i++) {
                    KeyboardStyle style = payload.getStyles().get(i);
                    String label = "styles[" + i + "]";
                    if (style == null || isBlank(style.getName()) || isBlank(style.getBankCategory()) || isBlank(style.getGenre())) {
                        errors.add(label + ": 'name', 'bankCategory', and 'genre' are required.");
                        continue;
                    }
                    String styleName = style.getName().trim();
                    String styleLabel = label + " ('" + styleName + "')";
                    String key = naturalKey(style.getSlotNumber(), style.getBankCategory(), styleName);
                    if (!seenStyleKeys.add(key)) {
                        errors.add(styleLabel + ": duplicate natural key in upload (" + key + ").");
                        continue;
                    }

                    ArrangerStyleValidator.validate(style, styleLabel, errors);
                    addOtsWarnings(style, styleLabel, availableVoiceNames, warnings);

                    if (existingStyleByKey.containsKey(key)) {
                        stylesToUpdate++;
                    } else {
                        stylesToCreate++;
                    }
                }
            }
        }

        ArrangerImportPreview preview = ArrangerImportPreview.builder()
                .keyboardAction(keyboardAction)
                .keyboardId(existingKeyboardId)
                .keyboardModel(model)
                .voicesToCreate(voicesToCreate)
                .voicesToUpdate(voicesToUpdate)
                .stylesToCreate(stylesToCreate)
                .stylesToUpdate(stylesToUpdate)
                .warnings(warnings)
                .errors(errors)
                .build();
        return new PreviewContext(preview, existingKeyboard, existingVoices, existingStyles);
    }

    public ArrangerImportPreview commit(ArrangerCatalogPayload payload) {
        PreviewContext ctx = buildPreview(payload);
        ArrangerImportPreview preview = ctx.preview;
        if (!preview.isValid()) {
            log.warn("Arranger catalog import rejected with {} validation error(s)", preview.getErrors().size());
            return preview;
        }

        Keyboard incomingKeyboard = payload.getKeyboard();
        String model = incomingKeyboard.getModel().trim();
        String normalizedReferenceUrl = UrlValidator.validateAndNormalize(incomingKeyboard.getReferenceUrl());
        Date now = new Date();

        List<String> cleanedStyleSections = KeyboardCapabilitiesValidator.cleanList(incomingKeyboard.getStyleSections());
        List<String> cleanedVoiceParts = KeyboardCapabilitiesValidator.cleanList(incomingKeyboard.getVoiceParts());
        Keyboard keyboardToSave;
        if (ctx.existingKeyboard != null) {
            keyboardToSave = ctx.existingKeyboard;
            keyboardToSave.setManufacturer(incomingKeyboard.getManufacturer());
            keyboardToSave.setModel(model);
            keyboardToSave.setSeries(incomingKeyboard.getSeries());
            keyboardToSave.setReferenceUrl(normalizedReferenceUrl);
            keyboardToSave.setNotes(incomingKeyboard.getNotes());
            keyboardToSave.setStyleSections(cleanedStyleSections);
            keyboardToSave.setOtsCount(incomingKeyboard.getOtsCount());
            keyboardToSave.setVoiceParts(cleanedVoiceParts);
            keyboardToSave.setModified(now);
        } else {
            keyboardToSave = Keyboard.builder()
                    .manufacturer(incomingKeyboard.getManufacturer())
                    .model(model)
                    .series(incomingKeyboard.getSeries())
                    .referenceUrl(normalizedReferenceUrl)
                    .notes(incomingKeyboard.getNotes())
                    .styleSections(cleanedStyleSections)
                    .otsCount(incomingKeyboard.getOtsCount())
                    .voiceParts(cleanedVoiceParts)
                    .created(now)
                    .modified(now)
                    .build();
        }

        Keyboard savedKeyboard = keyboardRepository.save(keyboardToSave);
        Long keyboardId = savedKeyboard.getId();
        preview.setKeyboardId(keyboardId);

        Map<String, Voice> voiceByName = new HashMap<>();
        for (Voice v : ctx.existingVoices) {
            if (!isBlank(v.getName())) {
                voiceByName.putIfAbsent(v.getName().trim().toLowerCase(Locale.ROOT), v);
            }
        }

        if (payload.getVoices() != null && !payload.getVoices().isEmpty()) {
            Map<String, Voice> existingVoiceByKey = new HashMap<>();
            for (Voice v : ctx.existingVoices) {
                String key = naturalKey(v.getSlotNumber(), v.getBankCategory(), v.getName());
                if (key != null) {
                    existingVoiceByKey.putIfAbsent(key, v);
                }
            }

            List<Voice> voicesToSave = new ArrayList<>(payload.getVoices().size());
            for (Voice incoming : payload.getVoices()) {
                String key = naturalKey(incoming.getSlotNumber(), incoming.getBankCategory(), incoming.getName());
                Voice existing = existingVoiceByKey.get(key);
                Voice toSave = Voice.builder()
                        .id(existing != null ? existing.getId() : null)
                        .keyboardId(keyboardId)
                        .slotNumber(incoming.getSlotNumber())
                        .bankCategory(incoming.getBankCategory().trim())
                        .bankPage(incoming.getBankPage())
                        .name(incoming.getName().trim())
                        .voiceType(incoming.getVoiceType())
                        .tags(incoming.getTags())
                        .notes(incoming.getNotes())
                        .favorite(existing != null && existing.isFavorite())
                        .build();
                voicesToSave.add(toSave);
            }
            List<Voice> savedVoices = voiceRepository.saveAll(voicesToSave);
            for (Voice v : savedVoices) {
                if (!isBlank(v.getName())) {
                    voiceByName.put(v.getName().trim().toLowerCase(Locale.ROOT), v);
                }
            }
        }

        if (payload.getStyles() != null && !payload.getStyles().isEmpty()) {
            Map<String, KeyboardStyle> existingStyleByKey = new HashMap<>();
            for (KeyboardStyle s : ctx.existingStyles) {
                String key = naturalKey(s.getSlotNumber(), s.getBankCategory(), s.getName());
                if (key != null) {
                    existingStyleByKey.putIfAbsent(key, s);
                }
            }

            List<KeyboardStyle> stylesToSave = new ArrayList<>(payload.getStyles().size());
            for (KeyboardStyle incoming : payload.getStyles()) {
                String key = naturalKey(incoming.getSlotNumber(), incoming.getBankCategory(), incoming.getName());
                KeyboardStyle existing = existingStyleByKey.get(key);

                List<OtsEntry> resolvedOts = resolveOtsEntries(incoming.getOtsEntries(), voiceByName);
                KeyboardStyle toSave = KeyboardStyle.builder()
                        .id(existing != null ? existing.getId() : null)
                        .keyboardId(keyboardId)
                        .slotNumber(incoming.getSlotNumber())
                        .bankCategory(incoming.getBankCategory().trim())
                        .bankPage(incoming.getBankPage())
                        .name(incoming.getName().trim())
                        .styleClass(incoming.getStyleClass())
                        .genre(incoming.getGenre().trim())
                        .subGenre(incoming.getSubGenre())
                        .timeSig(incoming.getTimeSig())
                        .feel(incoming.getFeel())
                        .defaultBpm(incoming.getDefaultBpm())
                        .bpmMin(incoming.getBpmMin())
                        .bpmMax(incoming.getBpmMax())
                        .energyTags(incoming.getEnergyTags())
                        .notes(incoming.getNotes())
                        .otsEntries(resolvedOts)
                        .favorite(existing != null && existing.isFavorite())
                        .build();
                stylesToSave.add(toSave);
            }
            styleRepository.saveAll(stylesToSave);
        }

        log.info("Committed arranger catalog import [KeyboardID={}, Model='{}', Action={}, Voices=+{} / ~{}, Styles=+{} / ~{}]",
                keyboardId, model, preview.getKeyboardAction(),
                preview.getVoicesToCreate(), preview.getVoicesToUpdate(),
                preview.getStylesToCreate(), preview.getStylesToUpdate());
        return preview;
    }

    private List<OtsEntry> resolveOtsEntries(List<OtsEntry> incoming, Map<String, Voice> voiceByName) {
        if (incoming == null || incoming.isEmpty()) {
            return incoming;
        }
        List<OtsEntry> resolved = new ArrayList<>(incoming.size());
        for (OtsEntry entry : incoming) {
            String trimmedName = entry.getVoiceName().trim();
            Voice matchedVoice = voiceByName.get(trimmedName.toLowerCase(Locale.ROOT));
            String trimmedPart = isBlank(entry.getPart()) ? null : entry.getPart().trim();
            resolved.add(OtsEntry.builder()
                    .slot(entry.getSlot())
                    .part(trimmedPart)
                    .voiceId(matchedVoice != null ? matchedVoice.getId() : null)
                    .voiceName(matchedVoice != null ? matchedVoice.getName() : trimmedName)
                    .build());
        }
        return resolved;
    }

    private void addOtsWarnings(
            KeyboardStyle style,
            String label,
            Set<String> availableVoiceNames,
            List<String> warnings) {
        if (style.getOtsEntries() == null || style.getOtsEntries().isEmpty()) {
            return;
        }
        for (OtsEntry entry : style.getOtsEntries()) {
            if (entry == null || isBlank(entry.getVoiceName())) {
                continue;
            }
            String normalizedVoiceName = entry.getVoiceName().trim().toLowerCase(Locale.ROOT);
            if (!availableVoiceNames.contains(normalizedVoiceName)) {
                warnings.add(label + ": OTS slot " + entry.getSlot() + " voice '" + entry.getVoiceName().trim()
                        + "' not found in keyboard voices (will store name only).");
            }
        }
    }

    static String naturalKey(Integer slotNumber, String bankCategory, String name) {
        if (slotNumber != null) {
            return "SLOT:" + slotNumber;
        }
        if (isBlank(bankCategory) || isBlank(name)) {
            return null;
        }
        return "NAME:" + bankCategory.trim().toLowerCase(Locale.ROOT) + "|" + name.trim().toLowerCase(Locale.ROOT);
    }

    private record PreviewContext(
            ArrangerImportPreview preview,
            Keyboard existingKeyboard,
            List<Voice> existingVoices,
            List<KeyboardStyle> existingStyles
    ) {
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
