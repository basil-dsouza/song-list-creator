package com.songlistcreator.core.application.common;

import com.songlistcreator.core.application.setlist.create.SetListCreator;
import com.songlistcreator.core.application.song.create.SongCreator;
import com.songlistcreator.core.domain.setlist.SetList;
import com.songlistcreator.core.domain.song.Song;
import com.songlistcreator.core.mock.InMemorySetListRepository;
import com.songlistcreator.core.mock.InMemorySongRepository;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UrlValidatorTest {

    @Test
    void acceptsValidHttpAndHttpsUrlsAndNormalizesBlanks() {
        assertThat(UrlValidator.validateAndNormalize(null)).isNull();
        assertThat(UrlValidator.validateAndNormalize("")).isNull();
        assertThat(UrlValidator.validateAndNormalize("   ")).isNull();
        assertThat(UrlValidator.validateAndNormalize("  https://example.com/sheet  "))
                .isEqualTo("https://example.com/sheet");
        assertThat(UrlValidator.validateAndNormalize("http://example.com/a?b=1"))
                .isEqualTo("http://example.com/a?b=1");
    }

    @Test
    void rejectsUnsafeOrMalformedUrls() {
        assertThatThrownBy(() -> UrlValidator.validateAndNormalize("javascript:alert(1)"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> UrlValidator.validateAndNormalize("data:text/html,<script>alert(1)</script>"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> UrlValidator.validateAndNormalize("ftp://example.com/file"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> UrlValidator.validateAndNormalize("file:///etc/passwd"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> UrlValidator.validateAndNormalize("https://"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void creatorsClearPrePopulatedIdsAndDoNotOverwriteExistingEntities() {
        InMemorySongRepository songRepo = new InMemorySongRepository();
        SongCreator songCreator = new SongCreator(songRepo);
        Song existingSong = songCreator.createSong(Song.builder().title("Original").build(), "u1");
        Song secondSong = songCreator.createSong(Song.builder().id(existingSong.getId()).title("New").build(), "u2");

        assertThat(secondSong.getId()).isNotEqualTo(existingSong.getId());
        assertThat(songRepo.findById(existingSong.getId()).orElseThrow().getTitle()).isEqualTo("Original");

        InMemorySetListRepository setListRepo = new InMemorySetListRepository();
        SetListCreator setListCreator = new SetListCreator(setListRepo);
        SetList existingList = setListCreator.createSetList(SetList.builder().name("Original Set").build(), "u1");
        SetList secondList = setListCreator.createSetList(SetList.builder().id(existingList.getId()).name("New Set").build(), "u2");

        assertThat(secondList.getId()).isNotEqualTo(existingList.getId());
        assertThat(setListRepo.findById(existingList.getId()).orElseThrow().getName()).isEqualTo("Original Set");
    }
}
