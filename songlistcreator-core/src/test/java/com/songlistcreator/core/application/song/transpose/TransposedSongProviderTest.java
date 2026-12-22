package com.songlistcreator.core.application.song.transpose;

import com.songlistcreator.core.domain.song.Song;
import com.songlistcreator.core.domain.song.Transposer;
import com.songlistcreator.core.mock.InMemorySongRepository;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class TransposedSongProviderTest {

    @Test
    void transposesCopyWithoutMutatingStoredSongAndKeepsOriginalKey() {
        InMemorySongRepository repo = new InMemorySongRepository();
        Song original = repo.save(Song.builder()
                .userId("default-user")
                .title("Test Song")
                .key("C")
                .lyrics("[C]Hello [G]world")
                .tags(new ArrayList<>(List.of("Worship")))
                .build());

        TransposedSongProvider provider = new TransposedSongProvider(repo, new Transposer());
        Optional<Song> result = provider.getTransposedSong(original.getId(), 2);

        assertThat(result).isPresent();
        assertThat(result.get().getLyrics()).isEqualTo("[D]Hello [A]world");
        assertThat(result.get().getKey()).isEqualTo("C");

        Song stored = repo.findById(original.getId()).orElseThrow();
        assertThat(stored.getLyrics()).isEqualTo("[C]Hello [G]world");
        assertThat(stored.getKey()).isEqualTo("C");

        result.get().getTags().add("Mutated");
        assertThat(stored.getTags()).containsExactly("Worship");
    }
}
