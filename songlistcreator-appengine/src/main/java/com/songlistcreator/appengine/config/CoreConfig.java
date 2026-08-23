package com.songlistcreator.appengine.config;

import com.songlistcreator.core.domain.song.SongRepository;
import com.songlistcreator.core.domain.setlist.SetListRepository;
import com.songlistcreator.core.domain.song.Transposer;

import com.songlistcreator.core.application.song.create.SongCreator;
import com.songlistcreator.core.application.song.update.SongUpdater;
import com.songlistcreator.core.application.song.get.SongProvider;
import com.songlistcreator.core.application.song.list.SongsProvider;
import com.songlistcreator.core.application.song.search.SongSearcher;
import com.songlistcreator.core.application.song.delete.SongDeleter;
import com.songlistcreator.core.application.song.transpose.TransposedSongProvider;
import com.songlistcreator.core.application.song.format.ChordProConverter;

import com.songlistcreator.core.application.setlist.create.SetListCreator;
import com.songlistcreator.core.application.setlist.get.SetListProvider;
import com.songlistcreator.core.application.setlist.list.SetListsProvider;
import com.songlistcreator.core.application.setlist.update.SetListUpdater;
import com.songlistcreator.core.application.setlist.delete.SetListDeleter;
import com.songlistcreator.core.application.setlist.add_song.SetListSongAdder;
import com.songlistcreator.core.application.setlist.remove_song.SetListSongRemover;
import com.songlistcreator.core.application.setlist.get_songs.SetListSongsProvider;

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
    @Bean public SongDeleter songDeleter(SongRepository r) { return new SongDeleter(r); }
    @Bean public TransposedSongProvider transposedSongProvider(SongRepository r, Transposer t) { return new TransposedSongProvider(r, t); }
    @Bean public ChordProConverter chordProConverter() { return new ChordProConverter(); }

    @Bean public SetListCreator setListCreator(SetListRepository r) { return new SetListCreator(r); }
    @Bean public SetListProvider setListProvider(SetListRepository r) { return new SetListProvider(r); }
    @Bean public SetListsProvider setListsProvider(SetListRepository r) { return new SetListsProvider(r); }
    @Bean public SetListUpdater setListUpdater(SetListRepository r) { return new SetListUpdater(r); }
    @Bean public SetListDeleter setListDeleter(SetListRepository r) { return new SetListDeleter(r); }
    @Bean public SetListSongAdder setListSongAdder(SetListRepository sr, SongProvider sp) { return new SetListSongAdder(sr, sp); }
    @Bean public SetListSongRemover setListSongRemover(SetListRepository r) { return new SetListSongRemover(r); }
    @Bean public SetListSongsProvider setListSongsProvider(SetListRepository sr, SongProvider sp) { return new SetListSongsProvider(sr, sp); }
}
