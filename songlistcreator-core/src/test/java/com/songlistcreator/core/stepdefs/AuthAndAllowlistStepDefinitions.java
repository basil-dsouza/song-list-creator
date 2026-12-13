package com.songlistcreator.core.stepdefs;

import com.songlistcreator.core.application.setlist.create.SetListCreator;
import com.songlistcreator.core.application.setlist.update.SetListUpdater;
import com.songlistcreator.core.application.song.create.SongCreator;
import com.songlistcreator.core.application.song.update.SongUpdater;
import com.songlistcreator.core.application.user.AllowedUserAdder;
import com.songlistcreator.core.application.user.AllowedUserRemover;
import com.songlistcreator.core.application.user.AllowedUsersProvider;
import com.songlistcreator.core.application.user.UserRoleResolver;
import com.songlistcreator.core.domain.setlist.SetList;
import com.songlistcreator.core.domain.song.Song;
import com.songlistcreator.core.domain.user.AllowedUser;
import com.songlistcreator.core.domain.user.UserRole;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.assertj.core.api.Assertions;

import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Map;

public class AuthAndAllowlistStepDefinitions {

    private final CoreTestContext context;
    private final AllowedUsersProvider usersProvider;
    private final AllowedUserAdder userAdder;
    private final AllowedUserRemover userRemover;
    private final SongCreator songCreator;
    private final SongUpdater songUpdater;
    private final SetListCreator setListCreator;
    private final SetListUpdater setListUpdater;

    private UserRoleResolver roleResolver;
    private Date capturedAddedAt;
    private Exception lastError;

    public AuthAndAllowlistStepDefinitions(CoreTestContext context) {
        this.context = context;
        this.usersProvider = new AllowedUsersProvider(context.getAllowedUserRepository());
        this.userAdder = new AllowedUserAdder(context.getAllowedUserRepository());
        this.userRemover = new AllowedUserRemover(context.getAllowedUserRepository());
        this.songCreator = new SongCreator(context.getSongRepository());
        this.songUpdater = new SongUpdater(context.getSongRepository());
        this.setListCreator = new SetListCreator(context.getSetListRepository());
        this.setListUpdater = new SetListUpdater(context.getSetListRepository());
        this.roleResolver = new UserRoleResolver(List.of(), context.getAllowedUserRepository());
    }

    @Given("configured admins are {string}")
    public void configured_admins_are(String csv) {
        List<String> admins = Arrays.asList(csv.split(","));
        this.roleResolver = new UserRoleResolver(admins, context.getAllowedUserRepository());
    }

    @Given("the allowlist contains {string} with note {string} added by {string}")
    public void allowlist_contains(String email, String note, String addedBy) {
        AllowedUser saved = userAdder.addAllowedUser(email, note, addedBy);
        this.capturedAddedAt = saved.getAddedAt();
    }

    @When("I add {string} to the allowlist with note {string} as {string}")
    public void i_add_to_allowlist(String email, String note, String addedBy) {
        AllowedUser saved = userAdder.addAllowedUser(email, note, addedBy);
        if (this.capturedAddedAt == null && "musician@example.com".equals(saved.getEmail())) {
            this.capturedAddedAt = saved.getAddedAt();
        }
    }

    @When("I remove {string} from the allowlist")
    public void i_remove_from_allowlist(String email) {
        boolean removed = userRemover.removeAllowedUser(email);
        Assertions.assertThat(removed).isTrue();
    }

    @When("I attempt to add {string} to the allowlist as {string}")
    public void i_attempt_to_add_invalid(String email, String addedBy) {
        lastError = null;
        try {
            userAdder.addAllowedUser(email, null, addedBy);
        } catch (Exception e) {
            lastError = e;
        }
    }

    @Then("adding to the allowlist fails with an error")
    public void adding_fails_with_error() {
        Assertions.assertThat(lastError).isInstanceOf(IllegalArgumentException.class);
    }

    @Then("resolving role for {string} returns {string}")
    public void resolving_role_returns(String email, String expectedRole) {
        UserRole actual = roleResolver.resolveRole(email);
        Assertions.assertThat(actual).isEqualTo(UserRole.valueOf(expectedRole));
    }

    @Then("the allowlist contains {int} users sorted by email:")
    public void allowlist_contains_sorted(int count, DataTable table) {
        List<AllowedUser> actual = usersProvider.listAllowedUsers();
        Assertions.assertThat(actual).hasSize(count);
        List<Map<String, String>> rows = table.asMaps(String.class, String.class);
        for (int i = 0; i < rows.size(); i++) {
            Map<String, String> row = rows.get(i);
            AllowedUser user = actual.get(i);
            Assertions.assertThat(user.getEmail()).isEqualTo(row.get("email"));
            String expectedNote = row.get("note");
            if (expectedNote == null || expectedNote.isEmpty()) {
                Assertions.assertThat(user.getNote()).isNull();
            } else {
                Assertions.assertThat(user.getNote()).isEqualTo(expectedNote);
            }
            Assertions.assertThat(user.getAddedBy()).isEqualTo(row.get("addedBy"));
        }
    }

    @Then("the allowlist user {string} has note {string} and a preserved addedAt timestamp")
    public void allowlist_user_preserved_timestamp(String email, String expectedNote) {
        AllowedUser user = context.getAllowedUserRepository().findByEmail(email).orElseThrow();
        Assertions.assertThat(user.getNote()).isEqualTo(expectedNote);
        Assertions.assertThat(user.getAddedAt()).isEqualTo(capturedAddedAt);
    }

    @Then("removing {string} from the allowlist returns false")
    public void removing_returns_false(String email) {
        Assertions.assertThat(userRemover.removeAllowedUser(email)).isFalse();
    }

    @When("actor {string} creates a song titled {string}")
    public void actor_creates_song(String actorEmail, String title) {
        songCreator.createSong(Song.builder().title(title).build(), context.getUserId(), actorEmail);
    }

    @When("actor {string} updates song {string} to title {string}")
    public void actor_updates_song(String actorEmail, String oldTitle, String newTitle) {
        Song existing = context.getSongRepository().findByUserId(context.getUserId()).stream()
                .filter(s -> oldTitle.equals(s.getTitle()))
                .findFirst()
                .orElseThrow();
        Song payload = Song.builder().title(newTitle).build();
        songUpdater.updateSong(existing.getId(), payload, context.getUserId(), actorEmail);
    }

    @Then("song {string} has createdBy {string} and modifiedBy {string}")
    public void song_has_audit_fields(String title, String expectedCreatedBy, String expectedModifiedBy) {
        Song song = context.getSongRepository().findByUserId(context.getUserId()).stream()
                .filter(s -> title.equals(s.getTitle()))
                .findFirst()
                .orElseThrow();
        Assertions.assertThat(song.getCreatedBy()).isEqualTo(expectedCreatedBy);
        Assertions.assertThat(song.getModifiedBy()).isEqualTo(expectedModifiedBy);
    }

    @When("actor {string} creates a set list named {string}")
    public void actor_creates_set_list(String actorEmail, String name) {
        setListCreator.createSetList(SetList.builder().name(name).build(), context.getUserId(), actorEmail);
    }

    @When("actor {string} updates set list {string} to name {string}")
    public void actor_updates_set_list(String actorEmail, String oldName, String newName) {
        SetList existing = context.getSetListRepository().findByUserId(context.getUserId()).stream()
                .filter(sl -> oldName.equals(sl.getName()))
                .findFirst()
                .orElseThrow();
        SetList payload = SetList.builder().name(newName).songs(existing.getSongs()).build();
        setListUpdater.updateSetList(existing.getId(), payload, context.getUserId(), actorEmail);
    }

    @Then("set list {string} has createdBy {string} and modifiedBy {string}")
    public void set_list_has_audit_fields(String name, String expectedCreatedBy, String expectedModifiedBy) {
        SetList setList = context.getSetListRepository().findByUserId(context.getUserId()).stream()
                .filter(sl -> name.equals(sl.getName()))
                .findFirst()
                .orElseThrow();
        Assertions.assertThat(setList.getCreatedBy()).isEqualTo(expectedCreatedBy);
        Assertions.assertThat(setList.getModifiedBy()).isEqualTo(expectedModifiedBy);
    }
}
