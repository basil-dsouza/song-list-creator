package com.songlistcreator.core.application.song.arranger;

import com.songlistcreator.core.domain.arranger.Keyboard;
import com.songlistcreator.core.domain.arranger.KeyboardRepository;
import com.songlistcreator.core.domain.arranger.KeyboardStyle;
import com.songlistcreator.core.domain.arranger.KeyboardStyleRepository;
import com.songlistcreator.core.domain.arranger.Voice;
import com.songlistcreator.core.domain.arranger.VoiceRepository;
import com.songlistcreator.core.domain.setlist.SetListEntry;
import com.songlistcreator.core.domain.song.ConfigVoice;
import com.songlistcreator.core.domain.song.SongArrangerConfig;
import com.songlistcreator.core.domain.song.SongArrangerConfigRepository;
import lombok.RequiredArgsConstructor;

import java.util.*;

@RequiredArgsConstructor
public class SongArrangerConfigsProvider {
    private final SongArrangerConfigRepository configRepository;
    private final KeyboardRepository keyboardRepository;
    private final KeyboardStyleRepository styleRepository;
    private final VoiceRepository voiceRepository;

    public List<SongArrangerConfigDTO> getConfigsForSong(Long songId) {
        if (songId == null) {
            return List.of();
        }
        List<SongArrangerConfig> configs = configRepository.findBySongId(songId);
        if (configs.isEmpty()) {
            return List.of();
        }
        configs.sort(Comparator
                .comparing(SongArrangerConfig::isDefault).reversed()
                .thenComparing(SongArrangerConfig::getId, Comparator.nullsLast(Long::compareTo)));
        return hydrateBatch(configs);
    }

    public Optional<SongArrangerConfigDTO> getConfig(Long configId) {
        if (configId == null) {
            return Optional.empty();
        }
        return configRepository.findById(configId).map(c -> hydrateBatch(List.of(c)).get(0));
    }

    public List<SongArrangerConfigDTO> resolveForEntries(Long defaultKeyboardId, List<SetListEntry> entries) {
        if (entries == null || entries.isEmpty()) {
            return List.of();
        }

        List<Long> explicitIds = new ArrayList<>();
        boolean needsDefaultLookup = false;
        for (SetListEntry entry : entries) {
            if (entry == null) {
                continue;
            }
            Long cfgId = entry.getArrangerConfigId();
            if (cfgId != null && cfgId > 0L) {
                explicitIds.add(cfgId);
            } else if (cfgId == null && defaultKeyboardId != null) {
                needsDefaultLookup = true;
            }
        }

        Map<Long, SongArrangerConfig> explicitById = new HashMap<>();
        if (!explicitIds.isEmpty()) {
            for (SongArrangerConfig cfg : configRepository.findByIds(explicitIds)) {
                explicitById.put(cfg.getId(), cfg);
            }
        }

        Map<Long, SongArrangerConfig> defaultBySongId = new HashMap<>();
        if (needsDefaultLookup) {
            List<SongArrangerConfig> keyboardConfigs = configRepository.findByKeyboardId(defaultKeyboardId);
            Map<Long, List<SongArrangerConfig>> grouped = new HashMap<>();
            for (SongArrangerConfig cfg : keyboardConfigs) {
                if (cfg.getSongId() != null) {
                    grouped.computeIfAbsent(cfg.getSongId(), k -> new ArrayList<>()).add(cfg);
                }
            }
            for (Map.Entry<Long, List<SongArrangerConfig>> e : grouped.entrySet()) {
                List<SongArrangerConfig> list = e.getValue();
                SongArrangerConfig chosen = list.stream()
                        .filter(SongArrangerConfig::isDefault)
                        .findFirst()
                        .orElse(list.get(0));
                defaultBySongId.put(e.getKey(), chosen);
            }
        }

        List<SongArrangerConfig> selectedPerEntry = new ArrayList<>(entries.size());
        List<SongArrangerConfig> toHydrate = new ArrayList<>();
        for (SetListEntry entry : entries) {
            SongArrangerConfig selected = null;
            if (entry != null) {
                Long cfgId = entry.getArrangerConfigId();
                if (cfgId != null && cfgId > 0L) {
                    SongArrangerConfig explicit = explicitById.get(cfgId);
                    if (explicit != null && Objects.equals(explicit.getSongId(), entry.getSongId())) {
                        selected = explicit;
                    }
                } else if (cfgId == null && defaultKeyboardId != null && entry.getSongId() != null) {
                    selected = defaultBySongId.get(entry.getSongId());
                }
            }
            selectedPerEntry.add(selected);
            if (selected != null) {
                toHydrate.add(selected);
            }
        }

        if (toHydrate.isEmpty()) {
            return Collections.nCopies(entries.size(), null);
        }

        List<SongArrangerConfigDTO> hydrated = hydrateBatch(toHydrate);
        Map<Long, SongArrangerConfigDTO> dtoById = new HashMap<>();
        for (SongArrangerConfigDTO dto : hydrated) {
            dtoById.put(dto.getConfig().getId(), dto);
        }

        List<SongArrangerConfigDTO> result = new ArrayList<>(entries.size());
        for (SongArrangerConfig selected : selectedPerEntry) {
            result.add(selected != null ? dtoById.get(selected.getId()) : null);
        }
        return result;
    }

    private List<SongArrangerConfigDTO> hydrateBatch(List<SongArrangerConfig> configs) {
        Map<Long, Keyboard> keyboardMap = new HashMap<>();
        for (Keyboard kb : keyboardRepository.findAll()) {
            keyboardMap.put(kb.getId(), kb);
        }

        Set<Long> referencedKeyboardIds = new HashSet<>();
        for (SongArrangerConfig cfg : configs) {
            if (cfg.getKeyboardId() != null) {
                referencedKeyboardIds.add(cfg.getKeyboardId());
            }
        }

        Map<Long, KeyboardStyle> styleMap = new HashMap<>();
        Map<Long, Voice> voiceMap = new HashMap<>();
        for (Long kbId : referencedKeyboardIds) {
            for (KeyboardStyle s : styleRepository.findByKeyboardId(kbId)) {
                styleMap.put(s.getId(), s);
            }
            for (Voice v : voiceRepository.findByKeyboardId(kbId)) {
                voiceMap.put(v.getId(), v);
            }
        }

        List<SongArrangerConfigDTO> dtos = new ArrayList<>(configs.size());
        for (SongArrangerConfig cfg : configs) {
            Keyboard kb = keyboardMap.get(cfg.getKeyboardId());
            KeyboardStyle style = cfg.getKeyboardStyleId() != null
                    ? styleMap.get(cfg.getKeyboardStyleId())
                    : null;

            List<ResolvedConfigVoice> resolvedVoices = new ArrayList<>();
            if (cfg.getVoices() != null) {
                for (ConfigVoice cv : cfg.getVoices()) {
                    Voice v = cv.getVoiceId() != null ? voiceMap.get(cv.getVoiceId()) : null;
                    resolvedVoices.add(ResolvedConfigVoice.builder()
                            .part(cv.getPart())
                            .voiceId(v != null ? v.getId() : cv.getVoiceId())
                            .voiceName(v != null ? v.getName() : cv.getVoiceName())
                            .slotNumber(v != null ? v.getSlotNumber() : null)
                            .bankCategory(v != null ? v.getBankCategory() : null)
                            .bankPage(v != null ? v.getBankPage() : null)
                            .voiceType(v != null ? v.getVoiceType() : null)
                            .build());
                }
            }

            dtos.add(SongArrangerConfigDTO.builder()
                    .config(cfg)
                    .keyboardModel(kb != null ? kb.getModel() : null)
                    .keyboardManufacturer(kb != null ? kb.getManufacturer() : null)
                    .keyboardSeries(kb != null ? kb.getSeries() : null)
                    .style(style)
                    .voices(resolvedVoices)
                    .build());
        }
        return dtos;
    }
}
