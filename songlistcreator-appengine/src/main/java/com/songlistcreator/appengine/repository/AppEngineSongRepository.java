package com.songlistcreator.appengine.repository;

import com.songlistcreator.appengine.domain.SongRecord;
import com.songlistcreator.core.domain.song.Song;
import com.songlistcreator.core.domain.song.SongRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

@Repository
@RequiredArgsConstructor
@Profile("!local")
public class AppEngineSongRepository implements SongRepository {

    private final SongRecordRepository songRecordRepository;

    @Override
    public Song save(Song song) {
        SongRecord entity = SongRecord.fromDomain(song);
        return songRecordRepository.save(entity).toDomain();
    }

    @Override
    public List<Song> saveAll(List<Song> songs) {
        if (songs == null || songs.isEmpty()) {
            return Collections.emptyList();
        }
        List<SongRecord> records = songs.stream()
                .map(SongRecord::fromDomain)
                .collect(Collectors.toList());
        List<Song> saved = new ArrayList<>();
        for (SongRecord record : songRecordRepository.saveAll(records)) {
            saved.add(record.toDomain());
        }
        return saved;
    }

    @Override
    public Optional<Song> findById(Long id) {
        return songRecordRepository.findById(id).map(SongRecord::toDomain);
    }

    @Override
    public void deleteById(Long id) {
        songRecordRepository.deleteById(id);
    }

    @Override
    public List<Song> findByUserId(String userId) {
        return songRecordRepository.findByUserId(userId).stream()
                .map(SongRecord::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<Song> findByUserIdAndTitle(String userId, String title) {
        if (title == null) {
            return Collections.emptyList();
        }
        String needle = title.toLowerCase(Locale.ROOT);
        return songRecordRepository.findByUserId(userId).stream()
                .filter(r -> r.getTitle() != null && r.getTitle().toLowerCase(Locale.ROOT).contains(needle))
                .map(SongRecord::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<Song> findByUserIdAndArtist(String userId, String artist) {
        if (artist == null) {
            return Collections.emptyList();
        }
        String needle = artist.toLowerCase(Locale.ROOT);
        return songRecordRepository.findByUserId(userId).stream()
                .filter(r -> r.getArtist() != null && r.getArtist().toLowerCase(Locale.ROOT).contains(needle))
                .map(SongRecord::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<Song> findByUserIdAndTag(String userId, String tag) {
        return songRecordRepository.findByUserIdAndTags(userId, tag).stream()
                .map(SongRecord::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<Song> findByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Collections.emptyList();
        }
        return StreamSupport.stream(songRecordRepository.findAllById(ids).spliterator(), false)
                .map(SongRecord::toDomain)
                .collect(Collectors.toList());
    }
}
