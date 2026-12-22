package com.songlistcreator.appengine.repository;

import com.songlistcreator.appengine.domain.SetListRecord;
import com.songlistcreator.core.domain.setlist.SetList;
import com.songlistcreator.core.domain.setlist.SetListRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

@Repository
@Profile("!local")
@RequiredArgsConstructor
public class AppEngineSetListRepository implements SetListRepository {

    private final SetListRecordRepository setListRecordRepository;

    @Override
    public SetList save(SetList setList) {
        SetListRecord record = SetListRecord.fromDomain(setList);
        return setListRecordRepository.save(record).toDomain();
    }

    @Override
    public List<SetList> saveAll(List<SetList> setLists) {
        if (setLists == null || setLists.isEmpty()) {
            return Collections.emptyList();
        }
        List<SetListRecord> records = setLists.stream()
                .map(SetListRecord::fromDomain)
                .collect(Collectors.toList());
        List<SetList> saved = new ArrayList<>();
        for (SetListRecord record : setListRecordRepository.saveAll(records)) {
            saved.add(record.toDomain());
        }
        return saved;
    }

    @Override
    public Optional<SetList> findById(Long id) {
        return setListRecordRepository.findById(id).map(SetListRecord::toDomain);
    }

    @Override
    public void deleteById(Long id) {
        setListRecordRepository.deleteById(id);
    }

    @Override
    public List<SetList> findByUserId(String userId) {
        return setListRecordRepository.findByUserId(userId).stream()
                .map(SetListRecord::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<SetList> findAll() {
        return StreamSupport.stream(setListRecordRepository.findAll().spliterator(), false)
                .map(SetListRecord::toDomain)
                .collect(Collectors.toList());
    }
}
