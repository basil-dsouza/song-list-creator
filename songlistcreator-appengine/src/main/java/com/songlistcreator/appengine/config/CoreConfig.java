package com.songlistcreator.appengine.config;

import com.songlistcreator.core.domain.song.SongRepository;
import com.songlistcreator.core.domain.song.SongArrangerConfigRepository;
import com.songlistcreator.core.domain.setlist.SetListRepository;
import com.songlistcreator.core.domain.song.Transposer;

import com.songlistcreator.core.application.song.arranger.SongArrangerConfigCreator;
import com.songlistcreator.core.application.song.arranger.SongArrangerConfigDeleter;
import com.songlistcreator.core.application.song.arranger.SongArrangerConfigUpdater;
import com.songlistcreator.core.application.song.arranger.SongArrangerConfigsProvider;

import com.songlistcreator.core.application.song.create.SongCreator;
import com.songlistcreator.core.application.song.update.SongUpdater;
import com.songlistcreator.core.application.song.get.SongProvider;
import com.songlistcreator.core.application.song.list.SongsProvider;
import com.songlistcreator.core.application.song.search.SongSearcher;
import com.songlistcreator.core.application.song.delete.SongDeleter;
import com.songlistcreator.core.application.song.transpose.TransposedSongProvider;
import com.songlistcreator.core.application.song.format.ChordProConverter;
import com.songlistcreator.core.application.song.tags.SongTagDeleter;
import com.songlistcreator.core.application.song.tags.SongTagRenamer;
import com.songlistcreator.core.application.song.tags.SongTagsProvider;

import com.songlistcreator.core.application.setlist.create.SetListCreator;
import com.songlistcreator.core.application.setlist.get.SetListProvider;
import com.songlistcreator.core.application.setlist.list.SetListsProvider;
import com.songlistcreator.core.application.setlist.update.SetListUpdater;
import com.songlistcreator.core.application.setlist.delete.SetListDeleter;
import com.songlistcreator.core.application.setlist.add_song.SetListSongAdder;
import com.songlistcreator.core.application.setlist.remove_song.SetListSongRemover;
import com.songlistcreator.core.application.setlist.get_songs.SetListSongsProvider;

import com.songlistcreator.core.domain.arranger.KeyboardRepository;
import com.songlistcreator.core.domain.arranger.KeyboardStyleRepository;
import com.songlistcreator.core.domain.arranger.VoiceRepository;
import com.songlistcreator.core.application.arranger.keyboard.create.KeyboardCreator;
import com.songlistcreator.core.application.arranger.keyboard.update.KeyboardUpdater;
import com.songlistcreator.core.application.arranger.keyboard.get.KeyboardProvider;
import com.songlistcreator.core.application.arranger.keyboard.list.KeyboardsProvider;
import com.songlistcreator.core.application.arranger.keyboard.delete.KeyboardDeleter;
import com.songlistcreator.core.application.arranger.style.create.KeyboardStyleCreator;
import com.songlistcreator.core.application.arranger.style.update.KeyboardStyleUpdater;
import com.songlistcreator.core.application.arranger.style.list.KeyboardStylesProvider;
import com.songlistcreator.core.application.arranger.style.delete.KeyboardStyleDeleter;
import com.songlistcreator.core.application.arranger.voice.create.VoiceCreator;
import com.songlistcreator.core.application.arranger.voice.update.VoiceUpdater;
import com.songlistcreator.core.application.arranger.voice.list.VoicesProvider;
import com.songlistcreator.core.application.arranger.voice.delete.VoiceDeleter;
import com.songlistcreator.core.application.arranger.catalog.ArrangerCatalogImporter;
import com.songlistcreator.core.application.arranger.catalog.ArrangerCatalogExporter;

import com.songlistcreator.appengine.security.AuthProperties;
import com.songlistcreator.core.domain.user.AllowedUserRepository;
import com.songlistcreator.core.application.user.AllowedUserAdder;
import com.songlistcreator.core.application.user.AllowedUserRemover;
import com.songlistcreator.core.application.user.AllowedUsersProvider;
import com.songlistcreator.core.application.user.UserRoleResolver;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CoreConfig {

    @Bean
    public Transposer transposer() {
        return new Transposer();
    }

    @Bean public SongCreator songCreator(SongRepository r) { return new SongCreator(r); }
    @Bean public SongUpdater songUpdater(SongRepository r) { return new SongUpdater(r); }
    @Bean public SongProvider songProvider(SongRepository r) { return new SongProvider(r); }
    @Bean public SongsProvider songsProvider(SongRepository r) { return new SongsProvider(r); }
    @Bean public SongSearcher songSearcher(SongRepository r) { return new SongSearcher(r); }
    @Bean public SongDeleter songDeleter(SongRepository r, SongArrangerConfigRepository cr, SetListRepository slr) { return new SongDeleter(r, cr, slr); }
    @Bean public TransposedSongProvider transposedSongProvider(SongRepository r, Transposer t) { return new TransposedSongProvider(r, t); }
    @Bean public ChordProConverter chordProConverter() { return new ChordProConverter(); }
    @Bean public SongTagsProvider songTagsProvider(SongRepository r) { return new SongTagsProvider(r); }
    @Bean public SongTagRenamer songTagRenamer(SongRepository r) { return new SongTagRenamer(r); }
    @Bean public SongTagDeleter songTagDeleter(SongRepository r) { return new SongTagDeleter(r); }

    @Bean public SongArrangerConfigCreator songArrangerConfigCreator(
            SongRepository sr, KeyboardRepository kr, SongArrangerConfigRepository cr) {
        return new SongArrangerConfigCreator(sr, kr, cr);
    }
    @Bean public SongArrangerConfigUpdater songArrangerConfigUpdater(
            KeyboardRepository kr, SongArrangerConfigRepository cr) {
        return new SongArrangerConfigUpdater(kr, cr);
    }
    @Bean public SongArrangerConfigDeleter songArrangerConfigDeleter(SongArrangerConfigRepository cr) {
        return new SongArrangerConfigDeleter(cr);
    }
    @Bean public SongArrangerConfigsProvider songArrangerConfigsProvider(
            SongArrangerConfigRepository cr, KeyboardRepository kr, KeyboardStyleRepository sr, VoiceRepository vr) {
        return new SongArrangerConfigsProvider(cr, kr, sr, vr);
    }

    @Bean public SetListCreator setListCreator(SetListRepository r) { return new SetListCreator(r); }
    @Bean public SetListProvider setListProvider(SetListRepository r) { return new SetListProvider(r); }
    @Bean public SetListsProvider setListsProvider(SetListRepository r) { return new SetListsProvider(r); }
    @Bean public SetListUpdater setListUpdater(SetListRepository r) { return new SetListUpdater(r); }
    @Bean public SetListDeleter setListDeleter(SetListRepository r) { return new SetListDeleter(r); }
    @Bean public SetListSongAdder setListSongAdder(SetListRepository sr, SongProvider sp) { return new SetListSongAdder(sr, sp); }
    @Bean public SetListSongRemover setListSongRemover(SetListRepository r) { return new SetListSongRemover(r); }
    @Bean public SetListSongsProvider setListSongsProvider(
            SetListRepository sr, SongProvider sp, SongArrangerConfigsProvider acp, Transposer t) {
        return new SetListSongsProvider(sr, sp, acp, t);
    }

    @Bean public KeyboardCreator keyboardCreator(KeyboardRepository r) { return new KeyboardCreator(r); }
    @Bean public KeyboardUpdater keyboardUpdater(KeyboardRepository r) { return new KeyboardUpdater(r); }
    @Bean public KeyboardProvider keyboardProvider(KeyboardRepository r) { return new KeyboardProvider(r); }
    @Bean public KeyboardsProvider keyboardsProvider(
            KeyboardRepository kr, KeyboardStyleRepository sr, VoiceRepository vr, SongArrangerConfigRepository cr) {
        return new KeyboardsProvider(kr, sr, vr, cr);
    }
    @Bean public KeyboardDeleter keyboardDeleter(
            KeyboardRepository kr, KeyboardStyleRepository sr, VoiceRepository vr,
            SongArrangerConfigRepository cr, SetListRepository slr) {
        return new KeyboardDeleter(kr, sr, vr, cr, slr);
    }

    @Bean public KeyboardStyleCreator keyboardStyleCreator(KeyboardRepository kr, KeyboardStyleRepository sr) { return new KeyboardStyleCreator(kr, sr); }
    @Bean public KeyboardStyleUpdater keyboardStyleUpdater(KeyboardStyleRepository sr) { return new KeyboardStyleUpdater(sr); }
    @Bean public KeyboardStylesProvider keyboardStylesProvider(KeyboardStyleRepository sr) { return new KeyboardStylesProvider(sr); }
    @Bean public KeyboardStyleDeleter keyboardStyleDeleter(KeyboardStyleRepository sr) { return new KeyboardStyleDeleter(sr); }

    @Bean public VoiceCreator voiceCreator(KeyboardRepository kr, VoiceRepository vr) { return new VoiceCreator(kr, vr); }
    @Bean public VoiceUpdater voiceUpdater(VoiceRepository vr) { return new VoiceUpdater(vr); }
    @Bean public VoicesProvider voicesProvider(VoiceRepository vr) { return new VoicesProvider(vr); }
    @Bean public VoiceDeleter voiceDeleter(VoiceRepository vr) { return new VoiceDeleter(vr); }

    @Bean public ArrangerCatalogImporter arrangerCatalogImporter(KeyboardRepository kr, KeyboardStyleRepository sr, VoiceRepository vr) {
        return new ArrangerCatalogImporter(kr, sr, vr);
    }

    @Bean public ArrangerCatalogExporter arrangerCatalogExporter(KeyboardRepository kr, KeyboardStyleRepository sr, VoiceRepository vr) {
        return new ArrangerCatalogExporter(kr, sr, vr);
    }

    @Bean public UserRoleResolver userRoleResolver(AuthProperties authProperties, AllowedUserRepository allowedUserRepository) {
        return new UserRoleResolver(authProperties.getAdminEmailList(), allowedUserRepository);
    }

    @Bean public AllowedUsersProvider allowedUsersProvider(AllowedUserRepository r) {
        return new AllowedUsersProvider(r);
    }

    @Bean public AllowedUserAdder allowedUserAdder(AllowedUserRepository r) {
        return new AllowedUserAdder(r);
    }

    @Bean public AllowedUserRemover allowedUserRemover(AllowedUserRepository r) {
        return new AllowedUserRemover(r);
    }
}
