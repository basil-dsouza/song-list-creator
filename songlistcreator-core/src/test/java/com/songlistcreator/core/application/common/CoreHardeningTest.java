package com.songlistcreator.core.application.common;

import com.songlistcreator.core.application.arranger.catalog.ArrangerCatalogExporter;
import com.songlistcreator.core.application.arranger.catalog.ArrangerCatalogImporter;
import com.songlistcreator.core.application.arranger.catalog.ArrangerCatalogPayload;
import com.songlistcreator.core.application.arranger.catalog.ArrangerImportPreview;
import com.songlistcreator.core.application.arranger.keyboard.KeyboardCapabilitiesValidator;
import com.songlistcreator.core.application.arranger.keyboard.delete.KeyboardDeleter;
import com.songlistcreator.core.application.arranger.style.ArrangerStyleValidator;
import com.songlistcreator.core.application.setlist.add_song.SetListSongAdder;
import com.songlistcreator.core.application.setlist.remove_song.SetListSongRemover;
import com.songlistcreator.core.application.song.arranger.SongArrangerConfigCreator;
import com.songlistcreator.core.application.song.arranger.SongArrangerConfigDeleter;
import com.songlistcreator.core.application.song.delete.SongDeleter;
import com.songlistcreator.core.application.song.get.SongProvider;
import com.songlistcreator.core.application.song.tags.SongTagDeleter;
import com.songlistcreator.core.application.song.tags.SongTagRenamer;
import com.songlistcreator.core.application.user.EmailNormalizer;
import com.songlistcreator.core.domain.arranger.Keyboard;
import com.songlistcreator.core.domain.arranger.KeyboardStyle;
import com.songlistcreator.core.domain.arranger.OtsEntry;
import com.songlistcreator.core.domain.setlist.SetList;
import com.songlistcreator.core.domain.setlist.SetListEntry;
import com.songlistcreator.core.domain.song.Song;
import com.songlistcreator.core.domain.song.SongArrangerConfig;
import com.songlistcreator.core.mock.InMemoryKeyboardRepository;
import com.songlistcreator.core.mock.InMemoryKeyboardStyleRepository;
import com.songlistcreator.core.mock.InMemorySetListRepository;
import com.songlistcreator.core.mock.InMemorySongArrangerConfigRepository;
import com.songlistcreator.core.mock.InMemorySongRepository;
import com.songlistcreator.core.mock.InMemoryVoiceRepository;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CoreHardeningTest {

    @Test
    void emailNormalizerRejectsConsecutiveDotsControlCharsAndOverlength() {
        assertThat(EmailNormalizer.normalizeAndValidate("  Musician.One@Example.COM ")).isEqualTo("musician.one@example.com");
        assertThatThrownBy(() -> EmailNormalizer.normalizeAndValidate("a..b@example.com"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> EmailNormalizer.normalizeAndValidate("a@b..com"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> EmailNormalizer.normalizeAndValidate("a\u0007@example.com"))
                .isInstanceOf(IllegalArgumentException.class);
        String longEmail = "a".repeat(250) + "@b.com";
        assertThatThrownBy(() -> EmailNormalizer.normalizeAndValidate(longEmail))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void arrangerStyleValidatorChecksSlotBpmAndOts() {
        KeyboardStyle valid = KeyboardStyle.builder()
                .slotNumber(1)
                .defaultBpm(100)
                .bpmMin(80)
                .bpmMax(120)
                .otsEntries(List.of(OtsEntry.builder().slot(1).part("R1").voiceName("Piano").build()))
                .build();
        assertThatCode(() -> ArrangerStyleValidator.validateOrThrow(valid)).doesNotThrowAnyException();

        assertThatThrownBy(() -> ArrangerStyleValidator.validateOrThrow(KeyboardStyle.builder().slotNumber(0).build()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ArrangerStyleValidator.validateOrThrow(KeyboardStyle.builder().bpmMin(130).bpmMax(90).build()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ArrangerStyleValidator.validateOrThrow(KeyboardStyle.builder().defaultBpm(-10).build()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ArrangerStyleValidator.validateOrThrow(KeyboardStyle.builder()
                .otsEntries(List.of(OtsEntry.builder().slot(5).voiceName("Piano").build())).build()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ArrangerStyleValidator.validateOrThrow(KeyboardStyle.builder()
                .otsEntries(List.of(
                        OtsEntry.builder().slot(1).part("r1").voiceName("Piano").build(),
                        OtsEntry.builder().slot(1).part("R1").voiceName("Strings").build()
                )).build()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void tagRenameAndDeleteMatchCaseInsensitivelyAndTrackModifiedBy() {
        InMemorySongRepository repo = new InMemorySongRepository();
        Song song = repo.save(Song.builder()
                .userId("u1")
                .title("Joy")
                .tags(new ArrayList<>(List.of("Xmas", "Hymn")))
                .build());

        SongTagRenamer renamer = new SongTagRenamer(repo);
        assertThat(renamer.renameTag("u1", "xmas", "Christmas", "Editor@Test.com")).isEqualTo(1);
        Song afterRename = repo.findById(song.getId()).orElseThrow();
        assertThat(afterRename.getTags()).containsExactly("Christmas", "Hymn");
        assertThat(afterRename.getModifiedBy()).isEqualTo("editor@test.com");

        SongTagDeleter deleter = new SongTagDeleter(repo);
        assertThat(deleter.deleteTag("u1", "CHRISTMAS", "Admin@Test.com")).isEqualTo(1);
        Song afterDelete = repo.findById(song.getId()).orElseThrow();
        assertThat(afterDelete.getTags()).containsExactly("Hymn");
        assertThat(afterDelete.getModifiedBy()).isEqualTo("admin@test.com");
    }

    @Test
    void setListAdderAndRemoverSkipSaveWhenUnchanged() {
        AtomicInteger saveCalls = new AtomicInteger();
        InMemorySetListRepository setListRepo = new InMemorySetListRepository() {
            @Override
            public SetList save(SetList setList) {
                saveCalls.incrementAndGet();
                return super.save(setList);
            }
        };
        InMemorySongRepository songRepo = new InMemorySongRepository();
        Song song = songRepo.save(Song.builder().userId("u1").title("Song").build());
        SetList sl = setListRepo.save(SetList.builder().userId("u1").name("Set").songs(new ArrayList<>()).build());
        saveCalls.set(0);

        SetListSongAdder adder = new SetListSongAdder(setListRepo, new SongProvider(songRepo));
        adder.addSongToSetList(sl.getId(), 9999L, "u1");
        assertThat(saveCalls.get()).isZero();

        adder.addSongToSetList(sl.getId(), song.getId(), "u1");
        assertThat(saveCalls.get()).isEqualTo(1);

        adder.addSongToSetList(sl.getId(), song.getId(), "u1");
        assertThat(saveCalls.get()).isEqualTo(1);

        SetListSongRemover remover = new SetListSongRemover(setListRepo);
        remover.removeSongFromSetList(sl.getId(), 9999L, "u1");
        assertThat(saveCalls.get()).isEqualTo(1);

        remover.removeSongFromSetList(sl.getId(), song.getId(), "u1");
        assertThat(saveCalls.get()).isEqualTo(2);
    }

    @Test
    void deletingDefaultConfigPromotesSiblingDefault() {
        InMemorySongRepository songRepo = new InMemorySongRepository();
        InMemoryKeyboardRepository kbRepo = new InMemoryKeyboardRepository();
        InMemorySongArrangerConfigRepository cfgRepo = new InMemorySongArrangerConfigRepository();

        Song song = songRepo.save(Song.builder().userId("u1").title("Grace").build());
        Keyboard kb = kbRepo.save(Keyboard.builder().model("PSR-Test").build());

        SongArrangerConfigCreator creator = new SongArrangerConfigCreator(songRepo, kbRepo, cfgRepo);
        SongArrangerConfig first = creator.createConfig(song.getId(), SongArrangerConfig.builder().keyboardId(kb.getId()).label("A").isDefault(true).build());
        SongArrangerConfig second = creator.createConfig(song.getId(), SongArrangerConfig.builder().keyboardId(kb.getId()).label("B").isDefault(false).build());

        assertThat(first.isDefault()).isTrue();
        assertThat(second.isDefault()).isFalse();

        SongArrangerConfigDeleter deleter = new SongArrangerConfigDeleter(cfgRepo);
        assertThat(deleter.deleteConfig(song.getId(), first.getId())).isTrue();
        assertThat(cfgRepo.findById(second.getId()).orElseThrow().isDefault()).isTrue();
    }

    @Test
    void songDeleterRemovesStaleSetListEntries() {
        InMemorySongRepository songRepo = new InMemorySongRepository();
        InMemorySongArrangerConfigRepository cfgRepo = new InMemorySongArrangerConfigRepository();
        InMemorySetListRepository setListRepo = new InMemorySetListRepository();

        Song s1 = songRepo.save(Song.builder().userId("u1").title("Keep").build());
        Song s2 = songRepo.save(Song.builder().userId("u1").title("Delete").build());
        SetList sl = setListRepo.save(SetList.builder()
                .userId("u1")
                .name("Sunday")
                .songs(new ArrayList<>(List.of(
                        new SetListEntry(s1.getId(), 0, null),
                        new SetListEntry(s2.getId(), 2, null)
                )))
                .build());

        SongDeleter deleter = new SongDeleter(songRepo, cfgRepo, setListRepo);
        deleter.deleteSong(s2.getId());

        assertThat(songRepo.findById(s2.getId())).isEmpty();
        SetList updated = setListRepo.findById(sl.getId()).orElseThrow();
        assertThat(updated.getSongs()).extracting(SetListEntry::getSongId).containsExactly(s1.getId());
    }

    @Test
    void keyboardDeleterClearsStaleSetListKeyboardAndConfigRefs() {
        InMemorySongRepository songRepo = new InMemorySongRepository();
        InMemoryKeyboardRepository kbRepo = new InMemoryKeyboardRepository();
        InMemoryKeyboardStyleRepository styleRepo = new InMemoryKeyboardStyleRepository();
        InMemoryVoiceRepository voiceRepo = new InMemoryVoiceRepository();
        InMemorySongArrangerConfigRepository cfgRepo = new InMemorySongArrangerConfigRepository();
        InMemorySetListRepository setListRepo = new InMemorySetListRepository();

        Song song = songRepo.save(Song.builder().userId("u1").title("Grace").build());
        Keyboard kb1 = kbRepo.save(Keyboard.builder().model("SX700").build());
        Keyboard kb2 = kbRepo.save(Keyboard.builder().model("CVP305").build());

        SongArrangerConfigCreator creator = new SongArrangerConfigCreator(songRepo, kbRepo, cfgRepo);
        SongArrangerConfig cfg1 = creator.createConfig(song.getId(),
                SongArrangerConfig.builder().keyboardId(kb1.getId()).label("K1").isDefault(true).build());
        SongArrangerConfig cfg2 = creator.createConfig(song.getId(),
                SongArrangerConfig.builder().keyboardId(kb2.getId()).label("K2").isDefault(true).build());

        SetList sl1 = setListRepo.save(SetList.builder()
                .userId("u1")
                .name("Uses KB1")
                .keyboardId(kb1.getId())
                .songs(new ArrayList<>(List.of(
                        new SetListEntry(song.getId(), 0, cfg1.getId()),
                        new SetListEntry(song.getId(), 1, cfg2.getId())
                )))
                .build());
        SetList sl2 = setListRepo.save(SetList.builder()
                .userId("u1")
                .name("Uses KB2")
                .keyboardId(kb2.getId())
                .songs(new ArrayList<>(List.of(new SetListEntry(song.getId(), 0, cfg2.getId()))))
                .build());

        KeyboardDeleter deleter = new KeyboardDeleter(kbRepo, styleRepo, voiceRepo, cfgRepo, setListRepo);
        deleter.deleteKeyboard(kb1.getId());

        SetList updated1 = setListRepo.findById(sl1.getId()).orElseThrow();
        assertThat(updated1.getKeyboardId()).isNull();
        assertThat(updated1.getSongs().get(0).getArrangerConfigId()).isNull();
        assertThat(updated1.getSongs().get(1).getArrangerConfigId()).isEqualTo(cfg2.getId());

        SetList updated2 = setListRepo.findById(sl2.getId()).orElseThrow();
        assertThat(updated2.getKeyboardId()).isEqualTo(kb2.getId());
        assertThat(updated2.getSongs().get(0).getArrangerConfigId()).isEqualTo(cfg2.getId());
    }

    @Test
    void tagRenamerAndDeleterUseBatchedSaveAll() {
        AtomicInteger singleSaveCalls = new AtomicInteger();
        AtomicInteger batchSaveCalls = new AtomicInteger();
        InMemorySongRepository repo = new InMemorySongRepository() {
            @Override
            public Song save(Song song) {
                singleSaveCalls.incrementAndGet();
                return super.save(song);
            }

            @Override
            public List<Song> saveAll(List<Song> songs) {
                batchSaveCalls.incrementAndGet();
                List<Song> saved = new ArrayList<>(songs.size());
                for (Song song : songs) {
                    saved.add(super.save(song));
                }
                return saved;
            }
        };

        repo.save(Song.builder().userId("u1").title("A").tags(new ArrayList<>(List.of("Xmas", "Hymn"))).build());
        repo.save(Song.builder().userId("u1").title("B").tags(new ArrayList<>(List.of("xmas"))).build());
        singleSaveCalls.set(0);
        batchSaveCalls.set(0);

        SongTagRenamer renamer = new SongTagRenamer(repo);
        assertThat(renamer.renameTag("u1", "xmas", "Christmas", "admin@test.com")).isEqualTo(2);
        assertThat(singleSaveCalls.get()).isZero();
        assertThat(batchSaveCalls.get()).isEqualTo(1);

        SongTagDeleter deleter = new SongTagDeleter(repo);
        assertThat(deleter.deleteTag("u1", "Christmas", "admin@test.com")).isEqualTo(2);
        assertThat(singleSaveCalls.get()).isZero();
        assertThat(batchSaveCalls.get()).isEqualTo(2);
    }

    @Test
    void keyboardCapabilitiesValidationConfigEnforcementAndCatalogRoundTrip() {
        assertThatCode(() -> KeyboardCapabilitiesValidator.validateOtsCount(null)).doesNotThrowAnyException();
        assertThatCode(() -> KeyboardCapabilitiesValidator.validateOtsCount(0)).doesNotThrowAnyException();
        assertThatCode(() -> KeyboardCapabilitiesValidator.validateOtsCount(4)).doesNotThrowAnyException();
        assertThatThrownBy(() -> KeyboardCapabilitiesValidator.validateOtsCount(-1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> KeyboardCapabilitiesValidator.validateOtsCount(5))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(KeyboardCapabilitiesValidator.cleanList(List.of(" Main A ", "main a", "", "Main B")))
                .containsExactly("Main A", "Main B");

        InMemorySongRepository songRepo = new InMemorySongRepository();
        InMemoryKeyboardRepository kbRepo = new InMemoryKeyboardRepository();
        InMemoryKeyboardStyleRepository styleRepo = new InMemoryKeyboardStyleRepository();
        InMemoryVoiceRepository voiceRepo = new InMemoryVoiceRepository();
        InMemorySongArrangerConfigRepository cfgRepo = new InMemorySongArrangerConfigRepository();

        Song song = songRepo.save(Song.builder().userId("u1").title("Grace").build());
        Keyboard noOtsKb = kbRepo.save(Keyboard.builder().model("NoOTS").otsCount(0).build());
        Keyboard oneOtsKb = kbRepo.save(Keyboard.builder().model("PSR-E583").otsCount(1).build());

        SongArrangerConfigCreator creator = new SongArrangerConfigCreator(songRepo, kbRepo, cfgRepo);
        assertThatThrownBy(() -> creator.createConfig(song.getId(),
                SongArrangerConfig.builder().keyboardId(noOtsKb.getId()).otsSlot(1).build()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("does not support OTS");
        assertThatThrownBy(() -> creator.createConfig(song.getId(),
                SongArrangerConfig.builder().keyboardId(oneOtsKb.getId()).otsSlot(2).build()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("between 1 and 1");
        assertThatCode(() -> creator.createConfig(song.getId(),
                SongArrangerConfig.builder().keyboardId(oneOtsKb.getId()).otsSlot(1).build()))
                .doesNotThrowAnyException();

        ArrangerCatalogImporter importer = new ArrangerCatalogImporter(kbRepo, styleRepo, voiceRepo);
        ArrangerCatalogExporter exporter = new ArrangerCatalogExporter(kbRepo, styleRepo, voiceRepo);
        ArrangerCatalogPayload badPayload = ArrangerCatalogPayload.builder()
                .keyboard(Keyboard.builder().model("BadOts").otsCount(5).build())
                .build();
        assertThat(importer.preview(badPayload).isValid()).isFalse();

        ArrangerCatalogPayload validPayload = ArrangerCatalogPayload.builder()
                .keyboard(Keyboard.builder()
                        .manufacturer("Yamaha")
                        .model("CapTest")
                        .styleSections(List.of("Main A", "main a", "Main B"))
                        .otsCount(2)
                        .voiceParts(List.of("R1", "R2", "Left"))
                        .build())
                .build();
        ArrangerImportPreview committed = importer.commit(validPayload);
        assertThat(committed.isValid()).isTrue();
        ArrangerCatalogPayload exported = exporter.exportCatalog(committed.getKeyboardId()).orElseThrow();
        assertThat(exported.getKeyboard().getStyleSections()).containsExactly("Main A", "Main B");
        assertThat(exported.getKeyboard().getOtsCount()).isEqualTo(2);
        assertThat(exported.getKeyboard().getVoiceParts()).containsExactly("R1", "R2", "Left");
    }
}
