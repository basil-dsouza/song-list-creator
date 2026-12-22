package com.songlistcreator.core.stepdefs;

import com.songlistcreator.core.application.arranger.catalog.ArrangerCatalogExporter;
import com.songlistcreator.core.application.arranger.catalog.ArrangerCatalogImporter;
import com.songlistcreator.core.application.arranger.catalog.ArrangerCatalogPayload;
import com.songlistcreator.core.application.arranger.catalog.ArrangerImportPreview;
import com.songlistcreator.core.application.arranger.keyboard.create.KeyboardCreator;
import com.songlistcreator.core.application.arranger.keyboard.delete.KeyboardDeleter;
import com.songlistcreator.core.application.arranger.keyboard.list.KeyboardsProvider;
import com.songlistcreator.core.application.arranger.keyboard.update.KeyboardUpdater;
import com.songlistcreator.core.application.arranger.style.create.KeyboardStyleCreator;
import com.songlistcreator.core.application.arranger.style.delete.KeyboardStyleDeleter;
import com.songlistcreator.core.application.arranger.style.list.KeyboardStylesProvider;
import com.songlistcreator.core.application.arranger.style.update.KeyboardStyleUpdater;
import com.songlistcreator.core.application.arranger.voice.create.VoiceCreator;
import com.songlistcreator.core.application.arranger.voice.delete.VoiceDeleter;
import com.songlistcreator.core.application.arranger.voice.list.VoicesProvider;
import com.songlistcreator.core.application.arranger.voice.update.VoiceUpdater;
import com.songlistcreator.core.domain.arranger.Keyboard;
import com.songlistcreator.core.domain.arranger.KeyboardStyle;
import com.songlistcreator.core.domain.arranger.OtsEntry;
import com.songlistcreator.core.domain.arranger.Voice;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.assertj.core.api.Assertions;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

public class ArrangerCatalogStepDefinitions {

    private final CoreTestContext context;
    private final KeyboardCreator keyboardCreator;
    private final KeyboardUpdater keyboardUpdater;
    private final KeyboardsProvider keyboardsProvider;
    private final KeyboardDeleter keyboardDeleter;
    private final KeyboardStyleCreator styleCreator;
    private final KeyboardStyleUpdater styleUpdater;
    private final KeyboardStylesProvider stylesProvider;
    private final KeyboardStyleDeleter styleDeleter;
    private final VoiceCreator voiceCreator;
    private final VoiceUpdater voiceUpdater;
    private final VoicesProvider voicesProvider;
    private final VoiceDeleter voiceDeleter;
    private final ArrangerCatalogImporter catalogImporter;
    private final ArrangerCatalogExporter catalogExporter;

    private Exception lastError;
    private ArrangerCatalogPayload pendingPayload;
    private KeyboardStyle lastPayloadStyle;
    private ArrangerImportPreview lastPreview;
    private ArrangerCatalogPayload exportedPayload;
    private Long rememberedVoiceId;
    private Long rememberedStyleId;

    public ArrangerCatalogStepDefinitions(CoreTestContext context) {
        this.context = context;
        this.keyboardCreator = new KeyboardCreator(context.getKeyboardRepository());
        this.keyboardUpdater = new KeyboardUpdater(context.getKeyboardRepository());
        this.keyboardsProvider = new KeyboardsProvider(
                context.getKeyboardRepository(), context.getStyleRepository(),
                context.getVoiceRepository(), context.getSongArrangerConfigRepository());
        this.keyboardDeleter = new KeyboardDeleter(
                context.getKeyboardRepository(), context.getStyleRepository(),
                context.getVoiceRepository(), context.getSongArrangerConfigRepository(),
                context.getSetListRepository());
        this.styleCreator = new KeyboardStyleCreator(context.getKeyboardRepository(), context.getStyleRepository());
        this.styleUpdater = new KeyboardStyleUpdater(context.getStyleRepository());
        this.stylesProvider = new KeyboardStylesProvider(context.getStyleRepository());
        this.styleDeleter = new KeyboardStyleDeleter(context.getStyleRepository());
        this.voiceCreator = new VoiceCreator(context.getKeyboardRepository(), context.getVoiceRepository());
        this.voiceUpdater = new VoiceUpdater(context.getVoiceRepository());
        this.voicesProvider = new VoicesProvider(context.getVoiceRepository());
        this.voiceDeleter = new VoiceDeleter(context.getVoiceRepository());
        this.catalogImporter = new ArrangerCatalogImporter(
                context.getKeyboardRepository(), context.getStyleRepository(), context.getVoiceRepository());
        this.catalogExporter = new ArrangerCatalogExporter(
                context.getKeyboardRepository(), context.getStyleRepository(), context.getVoiceRepository());
    }

    @Given("the arranger catalog is empty")
    public void the_arranger_catalog_is_empty() {
        context.getKeyboardRepository().clear();
        context.getStyleRepository().clear();
        context.getVoiceRepository().clear();
        lastError = null;
        pendingPayload = null;
        lastPayloadStyle = null;
        lastPreview = null;
        exportedPayload = null;
        rememberedVoiceId = null;
        rememberedStyleId = null;
    }

    @Given("a keyboard {string} by {string} exists in the catalog")
    public void a_keyboard_by_exists_in_the_catalog(String model, String manufacturer) {
        keyboardCreator.createKeyboard(Keyboard.builder()
                .model(model)
                .manufacturer(manufacturer)
                .build());
    }

    @Given("a voice {string} exists on {string}")
    public void a_voice_exists_on(String voiceName, String model) {
        Keyboard kb = findKeyboard(model);
        voiceCreator.createVoice(kb.getId(), Voice.builder()
                .bankCategory("General")
                .name(voiceName)
                .build());
    }

    @Given("a style {string} exists on {string}")
    public void a_style_exists_on(String styleName, String model) {
        Keyboard kb = findKeyboard(model);
        styleCreator.createStyle(kb.getId(), KeyboardStyle.builder()
                .bankCategory("Pop")
                .name(styleName)
                .genre("Pop")
                .build());
    }

    @When("I create a keyboard with manufacturer {string}, model {string}, and series {string}")
    public void i_create_a_keyboard(String manufacturer, String model, String series) {
        keyboardCreator.createKeyboard(Keyboard.builder()
                .manufacturer(manufacturer)
                .model(model)
                .series(series)
                .build());
    }

    @When("I attempt to create a duplicate keyboard with model {string}")
    public void i_attempt_to_create_a_duplicate_keyboard(String model) {
        lastError = null;
        try {
            keyboardCreator.createKeyboard(Keyboard.builder().model(model).build());
        } catch (Exception e) {
            lastError = e;
        }
    }

    @When("I update keyboard {string} with series {string} and notes {string}")
    public void i_update_keyboard(String model, String series, String notes) {
        Keyboard kb = findKeyboard(model);
        keyboardUpdater.updateKeyboard(kb.getId(), Keyboard.builder()
                .manufacturer(kb.getManufacturer())
                .model(kb.getModel())
                .series(series)
                .notes(notes)
                .build());
    }

    @When("I add a voice to {string} with slot {int}, category {string}, name {string}, and type {string}")
    public void i_add_a_voice(String model, int slot, String category, String name, String type) {
        Keyboard kb = findKeyboard(model);
        voiceCreator.createVoice(kb.getId(), Voice.builder()
                .slotNumber(slot)
                .bankCategory(category)
                .name(name)
                .voiceType(type)
                .build());
    }

    @When("I update voice {string} on {string} to name {string} and tags {string}")
    public void i_update_voice(String oldName, String model, String newName, String tagsCsv) {
        Keyboard kb = findKeyboard(model);
        Voice voice = findVoice(kb.getId(), oldName);
        List<String> tags = Arrays.stream(tagsCsv.split(",")).map(String::trim).toList();
        voiceUpdater.updateVoice(kb.getId(), voice.getId(), Voice.builder()
                .slotNumber(voice.getSlotNumber())
                .bankCategory(voice.getBankCategory())
                .bankPage(voice.getBankPage())
                .name(newName)
                .voiceType(voice.getVoiceType())
                .tags(tags)
                .favorite(voice.isFavorite())
                .build());
    }

    @When("I mark voice {string} on {string} as favorite")
    @Given("voice {string} on {string} is marked as favorite")
    public void i_mark_voice_as_favorite(String voiceName, String model) {
        Keyboard kb = findKeyboard(model);
        Voice voice = findVoice(kb.getId(), voiceName);
        rememberedVoiceId = voice.getId();
        voiceUpdater.updateFavorite(kb.getId(), voice.getId(), true);
    }

    @When("I delete voice {string} from {string}")
    public void i_delete_voice(String voiceName, String model) {
        Keyboard kb = findKeyboard(model);
        Voice voice = findVoice(kb.getId(), voiceName);
        voiceDeleter.deleteVoice(kb.getId(), voice.getId());
    }

    @When("I add a style to {string} with category {string}, page {int}, name {string}, genre {string}, and timeSig {string}")
    public void i_add_a_style(String model, String category, int page, String name, String genre, String timeSig) {
        Keyboard kb = findKeyboard(model);
        styleCreator.createStyle(kb.getId(), KeyboardStyle.builder()
                .bankCategory(category)
                .bankPage(page)
                .name(name)
                .genre(genre)
                .timeSig(timeSig)
                .build());
    }

    @When("I update style {string} on {string} with OTS slot {int} part {string} voice {string} and OTS slot {int} part {string} voice {string}")
    public void i_update_style_with_ots(
            String styleName, String model,
            int slot1, String part1, String voice1,
            int slot2, String part2, String voice2) {
        Keyboard kb = findKeyboard(model);
        KeyboardStyle style = findStyle(kb.getId(), styleName);
        List<OtsEntry> ots = List.of(
                OtsEntry.builder().slot(slot1).part(part1).voiceName(voice1).build(),
                OtsEntry.builder().slot(slot2).part(part2).voiceName(voice2).build()
        );
        styleUpdater.updateStyle(kb.getId(), style.getId(), KeyboardStyle.builder()
                .slotNumber(style.getSlotNumber())
                .bankCategory(style.getBankCategory())
                .bankPage(style.getBankPage())
                .name(style.getName())
                .genre(style.getGenre())
                .timeSig(style.getTimeSig())
                .otsEntries(ots)
                .favorite(style.isFavorite())
                .build());
    }

    @When("I mark style {string} on {string} as favorite")
    @Given("style {string} on {string} is marked as favorite")
    public void i_mark_style_as_favorite(String styleName, String model) {
        Keyboard kb = findKeyboard(model);
        KeyboardStyle style = findStyle(kb.getId(), styleName);
        rememberedStyleId = style.getId();
        styleUpdater.updateFavorite(kb.getId(), style.getId(), true);
    }

    @When("I delete style {string} from {string}")
    public void i_delete_style(String styleName, String model) {
        Keyboard kb = findKeyboard(model);
        KeyboardStyle style = findStyle(kb.getId(), styleName);
        styleDeleter.deleteStyle(kb.getId(), style.getId());
    }

    @When("I delete keyboard {string}")
    public void i_delete_keyboard(String model) {
        Keyboard kb = findKeyboard(model);
        keyboardDeleter.deleteKeyboard(kb.getId());
    }

    @When("I prepare an import payload for keyboard {string} with manufacturer {string}")
    public void i_prepare_an_import_payload(String model, String manufacturer) {
        pendingPayload = ArrangerCatalogPayload.builder()
                .keyboard(Keyboard.builder().model(model).manufacturer(manufacturer).build())
                .voices(new ArrayList<>())
                .styles(new ArrayList<>())
                .build();
        lastPayloadStyle = null;
    }

    @When("the import payload includes voice slot {int} category {string} name {string}")
    public void the_import_payload_includes_voice(int slot, String category, String name) {
        pendingPayload.getVoices().add(Voice.builder()
                .slotNumber(slot)
                .bankCategory(category)
                .name(name)
                .build());
    }

    @When("the import payload includes style slot {int} category {string} name {string} genre {string} bpmMin {int} defaultBpm {int} bpmMax {int}")
    public void the_import_payload_includes_style(
            int slot, String category, String name, String genre, int bpmMin, int defaultBpm, int bpmMax) {
        lastPayloadStyle = KeyboardStyle.builder()
                .slotNumber(slot)
                .bankCategory(category)
                .name(name)
                .genre(genre)
                .bpmMin(bpmMin)
                .defaultBpm(defaultBpm)
                .bpmMax(bpmMax)
                .otsEntries(new ArrayList<>())
                .build();
        pendingPayload.getStyles().add(lastPayloadStyle);
    }

    @When("that import style includes OTS slot {int} part {string} voice {string}")
    public void that_import_style_includes_ots(int slot, String part, String voiceName) {
        lastPayloadStyle.getOtsEntries().add(OtsEntry.builder()
                .slot(slot)
                .part(part)
                .voiceName(voiceName)
                .build());
    }

    @When("I preview the arranger catalog import")
    public void i_preview_the_arranger_catalog_import() {
        lastPreview = catalogImporter.preview(pendingPayload);
    }

    @When("I commit the arranger catalog import")
    public void i_commit_the_arranger_catalog_import() {
        lastPreview = catalogImporter.commit(pendingPayload);
    }

    @Given("a catalog has been imported for {string} with voice slot {int} category {string} name {string} and style slot {int} category {string} name {string} genre {string}")
    public void a_catalog_has_been_imported(
            String model, int vSlot, String vCat, String vName,
            int sSlot, String sCat, String sName, String genre) {
        ArrangerCatalogPayload payload = ArrangerCatalogPayload.builder()
                .keyboard(Keyboard.builder().model(model).build())
                .voices(List.of(Voice.builder().slotNumber(vSlot).bankCategory(vCat).name(vName).build()))
                .styles(List.of(KeyboardStyle.builder().slotNumber(sSlot).bankCategory(sCat).name(sName).genre(genre).build()))
                .build();
        lastPreview = catalogImporter.commit(payload);
    }

    @When("I re-import {string} with voice slot {int} category {string} name {string} and style slot {int} category {string} name {string} genre {string}")
    public void i_reimport(
            String model, int vSlot, String vCat, String vName,
            int sSlot, String sCat, String sName, String genre) {
        a_catalog_has_been_imported(model, vSlot, vCat, vName, sSlot, sCat, sName, genre);
    }

    @Given("a catalog has been imported for tab-only keyboard {string} with voice category {string} page {int} name {string}")
    @When("I re-import tab-only keyboard {string} with voice category {string} page {int} name {string}")
    public void import_tab_only_keyboard(String model, String category, int page, String name) {
        ArrangerCatalogPayload payload = ArrangerCatalogPayload.builder()
                .keyboard(Keyboard.builder().model(model).build())
                .voices(List.of(Voice.builder().bankCategory(category).bankPage(page).name(name).build()))
                .build();
        lastPreview = catalogImporter.commit(payload);
    }

    @When("I import voices-only for {string} with voice slot {int} category {string} name {string}")
    public void i_import_voices_only(String model, int slot, String category, String name) {
        lastPreview = catalogImporter.commit(ArrangerCatalogPayload.builder()
                .keyboard(Keyboard.builder().model(model).build())
                .voices(List.of(Voice.builder().slotNumber(slot).bankCategory(category).name(name).build()))
                .build());
    }

    @When("I import styles-only for {string} with style slot {int} category {string} name {string} genre {string} OTS slot {int} voice {string}")
    public void i_import_styles_only(String model, int slot, String category, String name, String genre, int otsSlot, String otsVoice) {
        lastPreview = catalogImporter.commit(ArrangerCatalogPayload.builder()
                .keyboard(Keyboard.builder().model(model).build())
                .styles(List.of(KeyboardStyle.builder()
                        .slotNumber(slot)
                        .bankCategory(category)
                        .name(name)
                        .genre(genre)
                        .otsEntries(List.of(OtsEntry.builder().slot(otsSlot).voiceName(otsVoice).build()))
                        .build()))
                .build());
    }

    @Given("a catalog has been imported for {string} with voice slot {int} category {string} name {string} and voice slot {int} category {string} name {string}")
    public void a_catalog_with_two_voices_imported(String model, int slot1, String cat1, String name1, int slot2, String cat2, String name2) {
        lastPreview = catalogImporter.commit(ArrangerCatalogPayload.builder()
                .keyboard(Keyboard.builder().model(model).build())
                .voices(List.of(
                        Voice.builder().slotNumber(slot1).bankCategory(cat1).name(name1).build(),
                        Voice.builder().slotNumber(slot2).bankCategory(cat2).name(name2).build()))
                .build());
    }

    @When("I export the catalog for keyboard {string}")
    public void i_export_the_catalog(String model) {
        Keyboard kb = findKeyboard(model);
        exportedPayload = catalogExporter.exportCatalog(kb.getId()).orElseThrow();
    }

    @Then("the catalog should contain {int} keyboard(s)")
    public void the_catalog_should_contain_keyboards(int count) {
        Assertions.assertThat(keyboardsProvider.listKeyboards()).hasSize(count);
    }

    @Then("the keyboard {string} should have manufacturer {string} and series {string}")
    public void the_keyboard_should_have_manufacturer_and_series(String model, String manufacturer, String series) {
        Keyboard kb = findKeyboard(model);
        Assertions.assertThat(kb.getManufacturer()).isEqualTo(manufacturer);
        Assertions.assertThat(kb.getSeries()).isEqualTo(series);
    }

    @Then("the keyboard {string} should have series {string} and notes {string}")
    public void the_keyboard_should_have_series_and_notes(String model, String series, String notes) {
        Keyboard kb = findKeyboard(model);
        Assertions.assertThat(kb.getSeries()).isEqualTo(series);
        Assertions.assertThat(kb.getNotes()).isEqualTo(notes);
    }

    @Then("the keyboard action should fail with an error containing {string}")
    public void the_keyboard_action_should_fail(String fragment) {
        Assertions.assertThat(lastError).isNotNull();
        Assertions.assertThat(lastError.getMessage()).contains(fragment);
    }

    @Then("keyboard {string} should have {int} voice(s)")
    public void keyboard_should_have_voices(String model, int count) {
        Keyboard kb = findKeyboard(model);
        Assertions.assertThat(voicesProvider.listVoices(kb.getId())).hasSize(count);
    }

    @Then("keyboard {string} should have {int} style(s)")
    public void keyboard_should_have_styles(String model, int count) {
        Keyboard kb = findKeyboard(model);
        Assertions.assertThat(stylesProvider.listStyles(kb.getId())).hasSize(count);
    }

    @Then("keyboard {string} should have {int} voice(s) and {int} style(s)")
    public void keyboard_should_have_voices_and_styles(String model, int voiceCount, int styleCount) {
        Keyboard kb = findKeyboard(model);
        Assertions.assertThat(voicesProvider.listVoices(kb.getId())).hasSize(voiceCount);
        Assertions.assertThat(stylesProvider.listStyles(kb.getId())).hasSize(styleCount);
    }

    @Then("voice {string} on {string} should be marked as favorite with tags {string}")
    public void voice_should_be_favorite_with_tags(String voiceName, String model, String tagsCsv) {
        Keyboard kb = findKeyboard(model);
        Voice voice = findVoice(kb.getId(), voiceName);
        List<String> expectedTags = Arrays.stream(tagsCsv.split(",")).map(String::trim).toList();
        Assertions.assertThat(voice.isFavorite()).isTrue();
        Assertions.assertThat(voice.getTags()).containsExactlyElementsOf(expectedTags);
    }

    @Then("style {string} on {string} should be marked as favorite with {int} OTS entries")
    public void style_should_be_favorite_with_ots(String styleName, String model, int otsCount) {
        Keyboard kb = findKeyboard(model);
        KeyboardStyle style = findStyle(kb.getId(), styleName);
        Assertions.assertThat(style.isFavorite()).isTrue();
        Assertions.assertThat(style.getOtsEntries()).hasSize(otsCount);
    }

    @Then("total voices across all keyboards should be {int}")
    public void total_voices_should_be(int count) {
        Assertions.assertThat(context.getVoiceRepository().findAll()).hasSize(count);
    }

    @Then("total styles across all keyboards should be {int}")
    public void total_styles_should_be(int count) {
        Assertions.assertThat(context.getStyleRepository().findAll()).hasSize(count);
    }

    @Then("the import preview should be valid with keyboardAction {string}")
    public void the_import_preview_should_be_valid(String action) {
        Assertions.assertThat(lastPreview.isValid()).isTrue();
        Assertions.assertThat(lastPreview.getKeyboardAction()).isEqualTo(action);
    }

    @Then("the import preview counts should be voicesToCreate {int}, voicesToUpdate {int}, stylesToCreate {int}, stylesToUpdate {int}")
    public void the_import_preview_counts(int vc, int vu, int sc, int su) {
        Assertions.assertThat(lastPreview.getVoicesToCreate()).isEqualTo(vc);
        Assertions.assertThat(lastPreview.getVoicesToUpdate()).isEqualTo(vu);
        Assertions.assertThat(lastPreview.getStylesToCreate()).isEqualTo(sc);
        Assertions.assertThat(lastPreview.getStylesToUpdate()).isEqualTo(su);
    }

    @Then("the import preview should contain {int} warning mentioning {string}")
    public void the_import_preview_warning(int count, String text) {
        Assertions.assertThat(lastPreview.getWarnings()).hasSize(count);
        Assertions.assertThat(lastPreview.getWarnings().get(0)).contains(text);
    }

    @Then("the import result should have keyboardAction {string}, voicesToCreate {int}, voicesToUpdate {int}, stylesToCreate {int}, stylesToUpdate {int}")
    public void the_import_result_counts(String action, int vc, int vu, int sc, int su) {
        Assertions.assertThat(lastPreview.isValid()).isTrue();
        Assertions.assertThat(lastPreview.getKeyboardAction()).isEqualTo(action);
        Assertions.assertThat(lastPreview.getVoicesToCreate()).isEqualTo(vc);
        Assertions.assertThat(lastPreview.getVoicesToUpdate()).isEqualTo(vu);
        Assertions.assertThat(lastPreview.getStylesToCreate()).isEqualTo(sc);
        Assertions.assertThat(lastPreview.getStylesToUpdate()).isEqualTo(su);
    }

    @Then("style {string} on {string} should have OTS slot {int} part {string} resolved to voice {string}")
    public void style_ots_should_resolve_to_voice(String styleName, String model, int slot, String part, String voiceName) {
        Keyboard kb = findKeyboard(model);
        KeyboardStyle style = findStyle(kb.getId(), styleName);
        Voice expectedVoice = findVoice(kb.getId(), voiceName);
        Optional<OtsEntry> match = style.getOtsEntries().stream()
                .filter(e -> e.getSlot() == slot && matchesPart(e.getPart(), part))
                .findFirst();
        Assertions.assertThat(match).isPresent();
        Assertions.assertThat(match.get().getVoiceId()).isEqualTo(expectedVoice.getId());
        Assertions.assertThat(match.get().getVoiceName()).isEqualTo(voiceName);
    }

    @Then("style {string} on {string} should have OTS slot {int} part {string} with unresolved voiceId and voiceName {string}")
    public void style_ots_should_have_unresolved_voice(String styleName, String model, int slot, String part, String voiceName) {
        Keyboard kb = findKeyboard(model);
        KeyboardStyle style = findStyle(kb.getId(), styleName);
        Optional<OtsEntry> match = style.getOtsEntries().stream()
                .filter(e -> e.getSlot() == slot && matchesPart(e.getPart(), part))
                .findFirst();
        Assertions.assertThat(match).isPresent();
        Assertions.assertThat(match.get().getVoiceId()).isNull();
        Assertions.assertThat(match.get().getVoiceName()).isEqualTo(voiceName);
    }

    @Then("voice {string} on {string} should retain its original ID and remain favorite")
    public void voice_retains_id_and_favorite(String voiceName, String model) {
        Keyboard kb = findKeyboard(model);
        Voice voice = findVoice(kb.getId(), voiceName);
        Assertions.assertThat(voice.getId()).isEqualTo(rememberedVoiceId);
        Assertions.assertThat(voice.isFavorite()).isTrue();
    }

    @Then("style {string} on {string} should retain its original ID and remain favorite")
    public void style_retains_id_and_favorite(String styleName, String model) {
        Keyboard kb = findKeyboard(model);
        KeyboardStyle style = findStyle(kb.getId(), styleName);
        Assertions.assertThat(style.getId()).isEqualTo(rememberedStyleId);
        Assertions.assertThat(style.isFavorite()).isTrue();
    }

    @Then("the import preview should be invalid with at least {int} errors")
    public void the_import_preview_should_be_invalid(int minErrors) {
        Assertions.assertThat(lastPreview.isValid()).isFalse();
        Assertions.assertThat(lastPreview.getErrors().size()).isGreaterThanOrEqualTo(minErrors);
    }

    @Then("the exported catalog should have model {string} and {int} voices ordered by slot {int} then {int}")
    public void exported_catalog_sorted(String model, int count, int firstSlot, int secondSlot) {
        Assertions.assertThat(exportedPayload.getKeyboard().getModel()).isEqualTo(model);
        Assertions.assertThat(exportedPayload.getVoices()).hasSize(count);
        Assertions.assertThat(exportedPayload.getVoices().get(0).getSlotNumber()).isEqualTo(firstSlot);
        Assertions.assertThat(exportedPayload.getVoices().get(1).getSlotNumber()).isEqualTo(secondSlot);
    }

    @Then("the exported voice {int} should have no internal id or keyboardId")
    public void exported_voice_clean(int idx) {
        Voice v = exportedPayload.getVoices().get(idx);
        Assertions.assertThat(v.getId()).isNull();
        Assertions.assertThat(v.getKeyboardId()).isNull();
        Assertions.assertThat(exportedPayload.getKeyboard().getId()).isNull();
    }

    private boolean matchesPart(String actualPart, String expectedPart) {
        String a = actualPart == null ? "" : actualPart;
        String e = expectedPart == null ? "" : expectedPart;
        return a.equals(e);
    }

    private Keyboard findKeyboard(String model) {
        return context.getKeyboardRepository().findByModelIgnoreCase(model).orElseThrow();
    }

    private Voice findVoice(Long keyboardId, String name) {
        return voicesProvider.listVoices(keyboardId).stream()
                .filter(v -> v.getName().equalsIgnoreCase(name))
                .findFirst()
                .orElseThrow();
    }

    private KeyboardStyle findStyle(Long keyboardId, String name) {
        return stylesProvider.listStyles(keyboardId).stream()
                .filter(s -> s.getName().equalsIgnoreCase(name))
                .findFirst()
                .orElseThrow();
    }
}
