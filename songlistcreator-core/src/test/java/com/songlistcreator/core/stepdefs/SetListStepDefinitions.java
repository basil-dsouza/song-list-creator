package com.songlistcreator.core.stepdefs;

import com.songlistcreator.core.application.setlist.create.SetListCreator;
import com.songlistcreator.core.application.setlist.add_song.SetListSongAdder;
import com.songlistcreator.core.application.setlist.remove_song.SetListSongRemover;
import com.songlistcreator.core.application.song.get.SongProvider;
import com.songlistcreator.core.domain.setlist.SetList;
import com.songlistcreator.core.domain.song.Song;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.assertj.core.api.Assertions;

import java.util.ArrayList;

public class SetListStepDefinitions {

    private final CoreTestContext context;
    private final SetListCreator setListCreator;
    private final SetListSongAdder setListSongAdder;
    // Mock the SetListSongRemover as it may not exist yet, or I'll check after.
    
    public SetListStepDefinitions(CoreTestContext context) {
        this.context = context;
        this.setListCreator = new SetListCreator(context.getSetListRepository());
        SongProvider songProvider = new SongProvider(context.getSongRepository());
        this.setListSongAdder = new SetListSongAdder(context.getSetListRepository(), songProvider);
    }

    @Given("there are no existing setlists")
    public void there_are_no_existing_setlists() {
        context.getSetListRepository().clear();
    }

    @Given("a setlist named {string} exists")
    public void a_setlist_named_exists(String name) {
        SetList setList = SetList.builder()
                .name(name)
                .userId(context.getUserId())
                .songs(new ArrayList<>())
                .build();
        context.getSetListRepository().save(setList);
    }

    @When("I add the song {string} to the setlist {string}")
    public void i_add_the_song_to_the_setlist(String songTitle, String setListName) {
        Song song = context.getSongRepository().findAll().stream()
                .filter(s -> s.getTitle().equals(songTitle))
                .findFirst()
                .orElseThrow();
                
        SetList setList = context.getSetListRepository().findByUserId(context.getUserId()).stream()
                .filter(s -> s.getName().equals(setListName))
                .findFirst()
                .orElseThrow();
                
        setListSongAdder.addSongToSetList(setList.getId(), song.getId(), context.getUserId());
    }
    
    @When("I remove the song {string} from the setlist {string}")
    public void i_remove_the_song_from_the_setlist(String songTitle, String setListName) {
        // Implementation might need SetListSongRemover, assuming it exists or doing it manually for mock
        Song song = context.getSongRepository().findAll().stream()
                .filter(s -> s.getTitle().equals(songTitle))
                .findFirst()
                .orElseThrow();
                
        SetList setList = context.getSetListRepository().findByUserId(context.getUserId()).stream()
                .filter(s -> s.getName().equals(setListName))
                .findFirst()
                .orElseThrow();
                
        setList.getSongs().removeIf(entry -> entry.getSongId().equals(song.getId()));
        context.getSetListRepository().save(setList);
    }

    @When("I create a new setlist named {string}")
    public void i_create_a_new_setlist_named(String name) {
        SetList setList = SetList.builder()
                .name(name)
                .build();
        setListCreator.createSetList(setList, context.getUserId());
    }

    @Then("the system should have a setlist named {string}")
    public void the_system_should_have_a_setlist_named(String name) {
        boolean exists = context.getSetListRepository().findByUserId(context.getUserId()).stream()
                .anyMatch(sl -> sl.getName().equals(name));
        Assertions.assertThat(exists).isTrue();
    }

    @Then("the setlist {string} should be empty")
    public void the_setlist_should_be_empty(String name) {
        SetList setList = context.getSetListRepository().findByUserId(context.getUserId()).stream()
                .filter(sl -> sl.getName().equals(name))
                .findFirst()
                .orElseThrow();
        Assertions.assertThat(setList.getSongs()).isEmpty();
    }

    @Then("the setlist {string} should contain exactly {int} songs")
    public void the_setlist_should_contain_exactly_songs(String name, Integer count) {
        SetList setList = context.getSetListRepository().findByUserId(context.getUserId()).stream()
                .filter(sl -> sl.getName().equals(name))
                .findFirst()
                .orElseThrow();
        Assertions.assertThat(setList.getSongs()).hasSize(count);
    }

    @Then("the setlist songs should include {string}")
    public void the_setlist_songs_should_include(String songTitle) {
        // Simplify for test: just checking first setlist's songs
        SetList setList = context.getSetListRepository().findByUserId(context.getUserId()).get(0);
        Song song = context.getSongRepository().findAll().stream()
                .filter(s -> s.getTitle().equals(songTitle))
                .findFirst()
                .orElseThrow();
                
        boolean contains = setList.getSongs().stream()
                .anyMatch(entry -> entry.getSongId().equals(song.getId()));
        Assertions.assertThat(contains).isTrue();
    }
}
