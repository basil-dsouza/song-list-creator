package com.songlistcreator.core.stepdefs;

import com.songlistcreator.core.application.arranger.keyboard.list.KeyboardSummaryDTO;
import com.songlistcreator.core.application.arranger.keyboard.list.KeyboardsProvider;
import com.songlistcreator.core.application.setlist.get_songs.SetListSongDTO;
import com.songlistcreator.core.application.setlist.get_songs.SetListSongsProvider;
import com.songlistcreator.core.application.song.arranger.SongArrangerConfigCreator;
import com.songlistcreator.core.application.song.arranger.SongArrangerConfigDTO;
import com.songlistcreator.core.application.song.arranger.SongArrangerConfigDeleter;
import com.songlistcreator.core.application.song.arranger.SongArrangerConfigUpdater;
import com.songlistcreator.core.application.song.arranger.SongArrangerConfigsProvider;
import com.songlistcreator.core.application.song.get.SongProvider;
import com.songlistcreator.core.domain.arranger.Keyboard;
import com.songlistcreator.core.domain.arranger.KeyboardStyle;
import com.songlistcreator.core.domain.arranger.Voice;
import com.songlistcreator.core.domain.setlist.SetList;
import com.songlistcreator.core.domain.setlist.SetListEntry;
import com.songlistcreator.core.domain.song.ConfigVoice;
import com.songlistcreator.core.domain.song.Song;
import com.songlistcreator.core.domain.song.SongArrangerConfig;
import com.songlistcreator.core.domain.song.Transposer;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.assertj.core.api.Assertions;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class SongArrangerConfigStepDefinitions {

    private final CoreTestContext context;
    private final SongArrangerConfigCreator configCreator;
    private final SongArrangerConfigUpdater configUpdater;
    private final SongArrangerConfigDeleter configDeleter;
    private final SongArrangerConfigsProvider configsProvider;
    private final KeyboardsProvider keyboardsProvider;
    private final SetListSongsProvider setListSongsProvider;

    public SongArrangerConfigStepDefinitions(CoreTestContext context) {
        this.context = context;
        this.configCreator = new SongArrangerConfigCreator(
                context.getSongRepository(), context.getKeyboardRepository(), context.getSongArrangerConfigRepository());
        this.configUpdater = new SongArrangerConfigUpdater(
                context.getKeyboardRepository(), context.getSongArrangerConfigRepository());
        this.configDeleter = new SongArrangerConfigDeleter(context.getSongArrangerConfigRepository());
        this.configsProvider = new SongArrangerConfigsProvider(
                context.getSongArrangerConfigRepository(), context.getKeyboardRepository(),
                context.getStyleRepository(), context.getVoiceRepository());
        this.keyboardsProvider = new KeyboardsProvider(
                context.getKeyboardRepository(), context.getStyleRepository(),
                context.getVoiceRepository(), context.getSongArrangerConfigRepository());
        SongProvider songProvider = new SongProvider(context.getSongRepository());
        this.setListSongsProvider = new SetListSongsProvider(
                context.getSetListRepository(), songProvider, configsProvider, new Transposer());
    }

    @Given("song arranger configs are empty")
    public void song_arranger_configs_are_empty() {
        context.getSongArrangerConfigRepository().clear();
    }

    @When("I add an arranger config to {string} for {string} labeled {string} with style {string} and default {word}")
    public void add_style_config(String songTitle, String model, String label, String styleName, String isDefaultStr) {
        Song song = findSong(songTitle);
        Keyboard kb = findKeyboard(model);
        KeyboardStyle style = findStyle(kb.getId(), styleName);
        configCreator.createConfig(song.getId(), SongArrangerConfig.builder()
                .keyboardId(kb.getId())
                .label(label)
                .keyboardStyleId(style.getId())
                .isDefault(Boolean.parseBoolean(isDefaultStr))
                .build());
    }

    @When("I add an arranger config to {string} for {string} labeled {string} with voice {string} and default {word}")
    public void add_voice_only_config(String songTitle, String model, String label, String voiceName, String isDefaultStr) {
        Song song = findSong(songTitle);
        Keyboard kb = findKeyboard(model);
        configCreator.createConfig(song.getId(), SongArrangerConfig.builder()
                .keyboardId(kb.getId())
                .label(label)
                .voices(List.of(ConfigVoice.builder().part("R1").voiceName(voiceName).build()))
                .isDefault(Boolean.parseBoolean(isDefaultStr))
                .build());
    }

    @When("I add an arranger config to {string} for {string} labeled {string} with style {string}, OTS {int}, voice part {string} named {string}, tempo {string}, registration {string}, and notes {string}")
    public void add_full_config(
            String songTitle, String model, String label, String styleName,
            int otsSlot, String part, String voiceName,
            String tempo, String registration, String notes) {
        Song song = findSong(songTitle);
        Keyboard kb = findKeyboard(model);
        KeyboardStyle style = findStyle(kb.getId(), styleName);
        Voice voice = context.getVoiceRepository().findByKeyboardId(kb.getId()).stream()
                .filter(v -> v.getName().equalsIgnoreCase(voiceName))
                .findFirst()
                .orElse(null);

        configCreator.createConfig(song.getId(), SongArrangerConfig.builder()
                .keyboardId(kb.getId())
                .label(label)
                .isDefault(true)
                .keyboardStyleId(style.getId())
                .otsSlot(otsSlot)
                .voices(List.of(ConfigVoice.builder()
                        .part(part)
                        .voiceId(voice != null ? voice.getId() : null)
                        .voiceName(voiceName)
                        .build()))
                .tempo(tempo)
                .registration(registration)
                .notes(notes)
                .build());
    }

    @When("I delete the arranger config labeled {string} from {string}")
    public void delete_config_by_label(String label, String songTitle) {
        Song song = findSong(songTitle);
        SongArrangerConfig cfg = findConfig(song.getId(), label);
        Assertions.assertThat(configDeleter.deleteConfig(song.getId(), cfg.getId())).isTrue();
    }

    @When("I create a setlist named {string} with default keyboard {string} containing:")
    public void create_setlist_with_keyboard_and_configs(String setListName, String model, DataTable table) {
        Keyboard kb = findKeyboard(model);
        List<SetListEntry> entries = new ArrayList<>();
        for (Map<String, String> row : table.asMaps(String.class, String.class)) {
            Song song = findSong(row.get("songTitle"));
            String mode = row.get("mode");
            Long cfgId = null;
            if ("none".equalsIgnoreCase(mode)) {
                cfgId = -1L;
            } else if ("explicit".equalsIgnoreCase(mode)) {
                cfgId = findConfig(song.getId(), row.get("label")).getId();
            }
            entries.add(new SetListEntry(song.getId(), 0, cfgId));
        }

        context.getSetListRepository().save(SetList.builder()
                .userId(context.getUserId())
                .name(setListName)
                .keyboardId(kb.getId())
                .songs(entries)
                .build());
    }

    @Then("song {string} should have {int} arranger config(s)")
    public void song_should_have_n_configs(String songTitle, int count) {
        Song song = findSong(songTitle);
        Assertions.assertThat(configsProvider.getConfigsForSong(song.getId())).hasSize(count);
    }

    @Then("the arranger config labeled {string} on {string} should be marked default")
    public void config_should_be_default(String label, String songTitle) {
        Song song = findSong(songTitle);
        Assertions.assertThat(findConfig(song.getId(), label).isDefault()).isTrue();
    }

    @Then("the arranger config labeled {string} on {string} should not be marked default")
    public void config_should_not_be_default(String label, String songTitle) {
        Song song = findSong(songTitle);
        Assertions.assertThat(findConfig(song.getId(), label).isDefault()).isFalse();
    }

    @Then("the hydrated config for {string} labeled {string} should include keyboard model {string}, style {string}, OTS {int}, registration {string}, and resolved voice {string}")
    public void hydrated_config_matches(
            String songTitle, String label, String model, String styleName,
            int otsSlot, String registration, String voiceName) {
        Song song = findSong(songTitle);
        SongArrangerConfigDTO dto = findDto(song.getId(), label);
        Assertions.assertThat(dto.getKeyboardModel()).isEqualTo(model);
        Assertions.assertThat(dto.getStyle()).isNotNull();
        Assertions.assertThat(dto.getStyle().getName()).isEqualTo(styleName);
        Assertions.assertThat(dto.getConfig().getOtsSlot()).isEqualTo(otsSlot);
        Assertions.assertThat(dto.getConfig().getRegistration()).isEqualTo(registration);
        Assertions.assertThat(dto.getVoices()).hasSize(1);
        Assertions.assertThat(dto.getVoices().get(0).getVoiceId()).isNotNull();
        Assertions.assertThat(dto.getVoices().get(0).getVoiceName()).isEqualTo(voiceName);
    }

    @Then("the hydrated config for {string} labeled {string} should still display fallback voice name {string}")
    public void hydrated_config_fallback_voice(String songTitle, String label, String voiceName) {
        Song song = findSong(songTitle);
        SongArrangerConfigDTO dto = findDto(song.getId(), label);
        Assertions.assertThat(dto.getVoices()).hasSize(1);
        Assertions.assertThat(dto.getVoices().get(0).getVoiceName()).isEqualTo(voiceName);
        Assertions.assertThat(dto.getVoices().get(0).getSlotNumber()).isNull();
    }

    @Then("keyboard {string} usage summary should report {int} song config(s)")
    public void keyboard_usage_reports_count(String model, int count) {
        KeyboardSummaryDTO summary = keyboardsProvider.listKeyboardSummaries().stream()
                .filter(s -> s.getKeyboard().getModel().equalsIgnoreCase(model))
                .findFirst()
                .orElseThrow();
        Assertions.assertThat(summary.getSongConfigCount()).isEqualTo(count);
    }

    @Then("song {string} should still exist in the library")
    public void song_should_still_exist(String songTitle) {
        Assertions.assertThat(context.getSongRepository().findAll())
                .anyMatch(s -> s.getTitle().equals(songTitle));
    }

    @Then("total song arranger configs in repository should be {int}")
    public void total_configs_should_be(int count) {
        Assertions.assertThat(context.getSongArrangerConfigRepository().findAll()).hasSize(count);
    }

    @Then("loading songs for setlist {string} should resolve:")
    public void loading_setlist_songs_should_resolve(String setListName, DataTable table) {
        SetList setList = context.getSetListRepository().findByUserId(context.getUserId()).stream()
                .filter(sl -> sl.getName().equals(setListName))
                .findFirst()
                .orElseThrow();

        List<SetListSongDTO> songs = setListSongsProvider.getSongsInSetList(setList.getId());
        List<Map<String, String>> rows = table.asMaps(String.class, String.class);
        Assertions.assertThat(songs).hasSize(rows.size());

        for (int i = 0; i < rows.size(); i++) {
            SetListSongDTO dto = songs.get(i);
            String expectedTitle = rows.get(i).get("songTitle");
            String expectedLabel = rows.get(i).get("expectedLabel");
            Assertions.assertThat(dto.getSong().getTitle()).isEqualTo(expectedTitle);
            if ("NONE".equalsIgnoreCase(expectedLabel)) {
                Assertions.assertThat(dto.getArrangerConfig()).isNull();
            } else {
                Assertions.assertThat(dto.getArrangerConfig()).isNotNull();
                Assertions.assertThat(dto.getArrangerConfig().getConfig().getLabel()).isEqualTo(expectedLabel);
            }
        }
    }

    private Song findSong(String title) {
        return context.getSongRepository().findAll().stream()
                .filter(s -> s.getTitle().equals(title))
                .findFirst()
                .orElseThrow();
    }

    private Keyboard findKeyboard(String model) {
        return context.getKeyboardRepository().findByModelIgnoreCase(model).orElseThrow();
    }

    private KeyboardStyle findStyle(Long keyboardId, String styleName) {
        return context.getStyleRepository().findByKeyboardId(keyboardId).stream()
                .filter(s -> s.getName().equalsIgnoreCase(styleName))
                .findFirst()
                .orElseThrow();
    }

    private SongArrangerConfig findConfig(Long songId, String label) {
        return context.getSongArrangerConfigRepository().findBySongId(songId).stream()
                .filter(c -> label.equals(c.getLabel()))
                .findFirst()
                .orElseThrow();
    }

    private SongArrangerConfigDTO findDto(Long songId, String label) {
        return configsProvider.getConfigsForSong(songId).stream()
                .filter(d -> label.equals(d.getConfig().getLabel()))
                .findFirst()
                .orElseThrow();
    }
}
