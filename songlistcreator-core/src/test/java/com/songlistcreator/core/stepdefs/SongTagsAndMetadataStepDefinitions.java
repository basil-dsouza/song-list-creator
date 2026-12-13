package com.songlistcreator.core.stepdefs;

import com.songlistcreator.core.application.song.create.SongCreator;
import com.songlistcreator.core.application.song.tags.SongTagDeleter;
import com.songlistcreator.core.application.song.tags.SongTagRenamer;
import com.songlistcreator.core.application.song.tags.SongTagsProvider;
import com.songlistcreator.core.application.song.tags.TagSummaryDTO;
import com.songlistcreator.core.application.song.update.SongUpdater;
import com.songlistcreator.core.domain.song.Song;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.assertj.core.api.Assertions;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

public class SongTagsAndMetadataStepDefinitions {

    private final CoreTestContext context;
    private final SongCreator songCreator;
    private final SongUpdater songUpdater;
    private final SongTagsProvider tagsProvider;
    private final SongTagRenamer tagRenamer;
    private final SongTagDeleter tagDeleter;

    private int lastBulkUpdatedCount;

    public SongTagsAndMetadataStepDefinitions(CoreTestContext context) {
        this.context = context;
        this.songCreator = new SongCreator(context.getSongRepository());
        this.songUpdater = new SongUpdater(context.getSongRepository());
        this.tagsProvider = new SongTagsProvider(context.getSongRepository());
        this.tagRenamer = new SongTagRenamer(context.getSongRepository());
        this.tagDeleter = new SongTagDeleter(context.getSongRepository());
    }

    @When("I create a song titled {string} with timeSignature {string}, tempo {string}, genre {string}, referenceUrl {string}, and rhythm {string}")
    public void create_song_with_metadata(String title, String timeSig, String tempo, String genre, String refUrl, String rhythm) {
        songCreator.createSong(Song.builder()
                .title(title)
                .timeSignature(timeSig)
                .tempo(tempo)
                .genre(genre)
                .referenceUrl(refUrl)
                .rhythm(rhythm)
                .build(), context.getUserId());
    }

    @When("I update song {string} with timeSignature {string} and tempo {string} leaving genre, referenceUrl, and rhythm null")
    public void update_song_metadata_preserving_untouched(String title, String timeSig, String tempo) {
        Song existing = findSong(title);
        Song payload = Song.builder()
                .title(existing.getTitle())
                .artist(existing.getArtist())
                .key(existing.getKey())
                .lyrics(existing.getLyrics())
                .timeSignature(timeSig)
                .tempo(tempo)
                .tags(existing.getTags())
                .build();
        songUpdater.updateSong(existing.getId(), payload, context.getUserId());
    }

    @When("I create a song titled {string} with tags {string}")
    public void create_song_with_tags(String title, String tagsCsv) {
        List<String> rawTags = Arrays.asList(tagsCsv.split(","));
        songCreator.createSong(Song.builder()
                .title(title)
                .tags(rawTags)
                .build(), context.getUserId());
    }

    @When("I rename tag {string} to {string}")
    public void rename_tag(String oldTag, String newTag) {
        lastBulkUpdatedCount = tagRenamer.renameTag(context.getUserId(), oldTag, newTag);
    }

    @When("I delete tag {string} from the library")
    public void delete_tag(String tag) {
        lastBulkUpdatedCount = tagDeleter.deleteTag(context.getUserId(), tag);
    }

    @Then("song {string} should have timeSignature {string} and tempo {string}")
    public void song_should_have_timesig_and_tempo(String title, String expectedTimeSig, String expectedTempo) {
        Song s = findSong(title);
        Assertions.assertThat(s.getTimeSignature()).isEqualTo(expectedTimeSig);
        Assertions.assertThat(s.getTempo()).isEqualTo(expectedTempo);
    }

    @Then("song {string} should have empty timeSignature and tempo {string}")
    public void song_should_have_empty_timesig_and_tempo(String title, String expectedTempo) {
        Song s = findSong(title);
        Assertions.assertThat(s.getTimeSignature()).isNull();
        Assertions.assertThat(s.getTempo()).isEqualTo(expectedTempo);
    }

    @Then("song {string} should still have genre {string}, referenceUrl {string}, and rhythm {string}")
    public void song_should_preserve_untouched_fields(String title, String genre, String refUrl, String rhythm) {
        Song s = findSong(title);
        Assertions.assertThat(s.getGenre()).isEqualTo(genre);
        Assertions.assertThat(s.getReferenceUrl()).isEqualTo(refUrl);
        Assertions.assertThat(s.getRhythm()).isEqualTo(rhythm);
    }

    @Then("song {string} should have exact tags {string}")
    public void song_should_have_exact_tags(String title, String expectedCsv) {
        Song s = findSong(title);
        List<String> expected = Arrays.stream(expectedCsv.split(",")).map(String::trim).toList();
        Assertions.assertThat(s.getTags()).containsExactlyElementsOf(expected);
    }

    @Then("listing library tags should return:")
    public void listing_library_tags_should_return(DataTable table) {
        List<TagSummaryDTO> actual = tagsProvider.listTags(context.getUserId());
        List<Map<String, String>> rows = table.asMaps(String.class, String.class);
        Assertions.assertThat(actual).hasSize(rows.size());
        for (int i = 0; i < rows.size(); i++) {
            Assertions.assertThat(actual.get(i).getName()).isEqualTo(rows.get(i).get("name"));
            Assertions.assertThat(actual.get(i).getCount()).isEqualTo(Integer.parseInt(rows.get(i).get("count")));
        }
    }

    @Then("the bulk tag operation should update {int} song(s)")
    public void bulk_tag_operation_count(int expectedCount) {
        Assertions.assertThat(lastBulkUpdatedCount).isEqualTo(expectedCount);
    }

    private Song findSong(String title) {
        return context.getSongRepository().findAll().stream()
                .filter(s -> s.getTitle().equals(title))
                .findFirst()
                .orElseThrow();
    }
}
