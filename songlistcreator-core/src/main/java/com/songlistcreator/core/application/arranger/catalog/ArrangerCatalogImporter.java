package com.songlistcreator.core.application.arranger.catalog;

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
    private final KeyboardRepository keyboardRepository;
    private final KeyboardStyleRepository styleRepository;
    private final VoiceRepository voiceRepository;

    public ArrangerImportPreview preview(ArrangerCatalogPayload payload) {
        List<String> errors = new ArrayList<>();
        List<String> warnings = new ArrayList<>();

        if (payload == null || payload.getKeyboard() == null || isBlank(payload.getKeyboard().getModel())) {
            errors.add("Keyboard object with a non-empty 'model' is required.");
            return ArrangerImportPreview.builder()
                    .errors(errors)
                    .warnings(warnings)
                    .build();
        }

        String model = payload.getKeyboard().getModel().trim();
        Optional<Keyboard> existingKeyboard = keyboardRepository.findByModelIgnoreCase(model);
        String keyboardAction = existingKeyboard.isPresent() ? "UPDATE" : "CREATE";
        Long existingKeyboardId = existingKeyboard.map(Keyboard::getId).orElse(null);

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
                availableVoiceNames.add(v.getName().trim().toLowerCase());
            }
        }

        int voicesToCreate = 0;
        int voicesToUpdate = 0;
        if (payload.getVoices() != null) {
            Set<String> seenVoiceKeys = new HashSet<>();
            for (int i = 0; i < payload.getVoices().size(); i++) {
                Voice voice = payload.getVoices().get(i);
                String label = "voices[" + i + "]";
                if (voice == null || isBlank(voice.getName()) || isBlank(voice.getBankCategory())) {
                    errors.add(label + ": 'name' and 'bankCategory' are required.");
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
                availableVoiceNames.add(voice.getName().trim().toLowerCase());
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
            Set<String> seenStyleKeys = new HashSet<>();
            for (int i = 0; i < payload.getStyles().size(); i++) {
                KeyboardStyle style = payload.getStyles().get(i);
                String label = "styles[" + i + "]";
                if (style == null || isBlank(style.getName()) || isBlank(style.getBankCategory()) || isBlank(style.getGenre())) {
                    errors.add(label + ": 'name', 'bankCategory', and 'genre' are required.");
                    continue;
                }
                String styleName = style.getName().trim();
                String key = naturalKey(style.getSlotNumber(), style.getBankCategory(), styleName);
                if (!seenStyleKeys.add(key)) {
                    errors.add(label + " ('" + styleName + "'): duplicate natural key in upload (" + key + ").");
                    continue;
                }

                validateBpm(style, label + " ('" + styleName + "')", errors);
                validateOts(style, label + " ('" + styleName + "')", availableVoiceNames, errors, warnings);

                if (existingStyleByKey.containsKey(key)) {
                    stylesToUpdate++;
                } else {
                    stylesToCreate++;
                }
            }
        }

        return ArrangerImportPreview.builder()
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
    }

    public ArrangerImportPreview commit(ArrangerCatalogPayload payload) {
        ArrangerImportPreview preview = preview(payload);
        if (!preview.isValid()) {
            log.warn("Arranger catalog import rejected with {} validation error(s)", preview.getErrors().size());
            return preview;
        }

        Keyboard incomingKeyboard = payload.getKeyboard();
        String model = incomingKeyboard.getModel().trim();
        Date now = new Date();

        Keyboard keyboardToSave = keyboardRepository.findByModelIgnoreCase(model)
                .map(existing -> {
                    existing.setManufacturer(incomingKeyboard.getManufacturer());
                    existing.setModel(model);
                    existing.setSeries(incomingKeyboard.getSeries());
                    existing.setReferenceUrl(incomingKeyboard.getReferenceUrl());
                    existing.setNotes(incomingKeyboard.getNotes());
                    existing.setModified(now);
                    return existing;
                })
                .orElseGet(() -> Keyboard.builder()
                        .manufacturer(incomingKeyboard.getManufacturer())
                        .model(model)
                        .series(incomingKeyboard.getSeries())
                        .referenceUrl(incomingKeyboard.getReferenceUrl())
                        .notes(incomingKeyboard.getNotes())
                        .created(now)
                        .modified(now)
                        .build());

        Keyboard savedKeyboard = keyboardRepository.save(keyboardToSave);
        Long keyboardId = savedKeyboard.getId();
        preview.setKeyboardId(keyboardId);

        if (payload.getVoices() != null && !payload.getVoices().isEmpty()) {
            Map<String, Voice> existingVoiceByKey = new HashMap<>();
            for (Voice v : voiceRepository.findByKeyboardId(keyboardId)) {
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
            voiceRepository.saveAll(voicesToSave);
        }

        Map<String, Voice> voiceByName = new HashMap<>();
        for (Voice v : voiceRepository.findByKeyboardId(keyboardId)) {
            if (!isBlank(v.getName())) {
                voiceByName.putIfAbsent(v.getName().trim().toLowerCase(), v);
            }
        }

        if (payload.getStyles() != null && !payload.getStyles().isEmpty()) {
            Map<String, KeyboardStyle> existingStyleByKey = new HashMap<>();
            for (KeyboardStyle s : styleRepository.findByKeyboardId(keyboardId)) {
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
            Voice matchedVoice = voiceByName.get(trimmedName.toLowerCase());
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

    private void validateBpm(KeyboardStyle style, String label, List<String> errors) {
        Integer def = style.getDefaultBpm();
        Integer min = style.getBpmMin();
        Integer max = style.getBpmMax();

        if (def != null && def <= 0) {
            errors.add(label + ": 'defaultBpm' must be positive.");
        }
        if (min != null && min <= 0) {
            errors.add(label + ": 'bpmMin' must be positive.");
        }
        if (max != null && max <= 0) {
            errors.add(label + ": 'bpmMax' must be positive.");
        }
        if (min != null && max != null && min > max) {
            errors.add(label + ": 'bpmMin' (" + min + ") cannot exceed 'bpmMax' (" + max + ").");
        }
        if (def != null && min != null && def < min) {
            errors.add(label + ": 'defaultBpm' (" + def + ") cannot be below 'bpmMin' (" + min + ").");
        }
        if (def != null && max != null && def > max) {
            errors.add(label + ": 'defaultBpm' (" + def + ") cannot exceed 'bpmMax' (" + max + ").");
        }
    }

    private void validateOts(
            KeyboardStyle style,
            String label,
            Set<String> availableVoiceNames,
            List<String> errors,
            List<String> warnings) {
        if (style.getOtsEntries() == null || style.getOtsEntries().isEmpty()) {
            return;
        }
        Set<String> seenSlotParts = new HashSet<>();
        for (OtsEntry entry : style.getOtsEntries()) {
            if (entry == null) {
                errors.add(label + ": null OTS entry.");
                continue;
            }
            if (entry.getSlot() < 1 || entry.getSlot() > 4) {
                errors.add(label + ": OTS slot must be between 1 and 4 (got " + entry.getSlot() + ").");
            }
            if (isBlank(entry.getVoiceName())) {
                errors.add(label + ": OTS slot " + entry.getSlot() + " requires a non-empty 'voiceName'.");
                continue;
            }
            String normPart = isBlank(entry.getPart()) ? "" : entry.getPart().trim().toUpperCase();
            String slotPartKey = entry.getSlot() + "|" + normPart;
            if (!seenSlotParts.add(slotPartKey)) {
                errors.add(label + ": duplicate OTS entry for slot " + entry.getSlot()
                        + (normPart.isEmpty() ? "" : " part " + normPart) + ".");
            }
            String normalizedVoiceName = entry.getVoiceName().trim().toLowerCase();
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
        return "NAME:" + bankCategory.trim().toLowerCase() + "|" + name.trim().toLowerCase();
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
