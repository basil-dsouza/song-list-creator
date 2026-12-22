package com.songlistcreator.core.application.common;

import com.songlistcreator.core.application.arranger.style.ArrangerStyleValidator;
import com.songlistcreator.core.application.setlist.add_song.SetListSongAdder;
import com.songlistcreator.core.application.setlist.remove_song.SetListSongRemover;
import com.songlistcreator.core.application.song.arranger.SongArrangerConfigCreator;
import com.songlistcreator.core.application.song.arranger.SongArrangerConfigDeleter;
import com.songlistcreator.core.application.song.get.SongProvider;
import com.songlistcreator.core.application.song.tags.SongTagDeleter;
import com.songlistcreator.core.application.song.tags.SongTagRenamer;
import com.songlistcreator.core.application.user.EmailNormalizer;
import com.songlistcreator.core.domain.arranger.Keyboard;
import com.songlistcreator.core.domain.arranger.KeyboardStyle;
import com.songlistcreator.core.domain.arranger.OtsEntry;
import com.songlistcreator.core.domain.setlist.SetList;
import com.songlistcreator.core.domain.song.Song;
import com.songlistcreator.core.domain.song.SongArrangerConfig;
import com.songlistcreator.core.mock.InMemoryKeyboardRepository;
import com.songlistcreator.core.mock.InMemorySetListRepository;
import com.songlistcreator.core.mock.InMemorySongArrangerConfigRepository;
import com.songlistcreator.core.mock.InMemorySongRepository;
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
}
