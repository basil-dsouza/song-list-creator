package com.songlistcreator.appengine.domain;

import com.google.cloud.spring.data.datastore.core.mapping.Entity;
import com.google.cloud.spring.data.datastore.core.mapping.Field;
import com.google.cloud.spring.data.datastore.core.mapping.Unindexed;
import com.songlistcreator.core.domain.setlist.SetList;
import com.songlistcreator.core.domain.setlist.SetListEntry;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;

import java.util.ArrayList;
import java.util.List;

@Entity(name = "setlists")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SetListRecord {

    @Id
    private Long id;
    private String userId;
    private String name;

    @Unindexed
    @Field(name = "keyboard_id")
    private Long keyboardId;

    @Unindexed
    private List<Long> songIds;

    @Unindexed
    private List<Integer> transpositions;

    @Unindexed
    @Field(name = "arranger_config_ids")
    private List<Long> arrangerConfigIds;

    @Unindexed
    @Field(name = "created_by")
    private String createdBy;

    @Unindexed
    @Field(name = "modified_by")
    private String modifiedBy;

    public SetList toDomain() {
        List<SetListEntry> songs = new ArrayList<>();
        if (songIds != null) {
            for (int i = 0; i < songIds.size(); i++) {
                int transposition = 0;
                if (transpositions != null && i < transpositions.size()) {
                    Integer stored = transpositions.get(i);
                    transposition = stored != null ? stored : 0;
                }
                Long arrangerConfigId = null;
                if (arrangerConfigIds != null && i < arrangerConfigIds.size()) {
                    Long stored = arrangerConfigIds.get(i);
                    if (stored != null && stored != 0L) {
                        arrangerConfigId = stored;
                    }
                }
                songs.add(new SetListEntry(songIds.get(i), transposition, arrangerConfigId));
            }
        }

        return SetList.builder()
                .id(this.id)
                .userId(this.userId)
                .name(this.name)
                .keyboardId(this.keyboardId)
                .songs(songs)
                .createdBy(this.createdBy)
                .modifiedBy(this.modifiedBy)
                .build();
    }

    public static SetListRecord fromDomain(SetList setList) {
        List<Long> ids = new ArrayList<>();
        List<Integer> trans = new ArrayList<>();
        List<Long> cfgIds = new ArrayList<>();

        if (setList.getSongs() != null) {
            for (SetListEntry entry : setList.getSongs()) {
                ids.add(entry.getSongId());
                trans.add(entry.getTransposition());
                cfgIds.add(entry.getArrangerConfigId() == null ? 0L : entry.getArrangerConfigId());
            }
        }

        return SetListRecord.builder()
                .id(setList.getId())
                .userId(setList.getUserId())
                .name(setList.getName())
                .keyboardId(setList.getKeyboardId())
                .songIds(ids)
                .transpositions(trans)
                .arrangerConfigIds(cfgIds)
                .createdBy(setList.getCreatedBy())
                .modifiedBy(setList.getModifiedBy())
                .build();
    }
}
