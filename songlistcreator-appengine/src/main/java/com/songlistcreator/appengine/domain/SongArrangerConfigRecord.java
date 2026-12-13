package com.songlistcreator.appengine.domain;

import com.google.cloud.spring.data.datastore.core.mapping.Entity;
import com.google.cloud.spring.data.datastore.core.mapping.Field;
import com.google.cloud.spring.data.datastore.core.mapping.Unindexed;
import com.songlistcreator.core.domain.song.ConfigVoice;
import com.songlistcreator.core.domain.song.SongArrangerConfig;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;

import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

@Entity(name = "song_arranger_configs")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SongArrangerConfigRecord {

    @Id
    private Long id;

    @Field(name = "song_id")
    private Long songId;

    @Field(name = "keyboard_id")
    private Long keyboardId;

    @Unindexed
    private String label;

    @Unindexed
    @Field(name = "is_default")
    private boolean isDefault;

    @Unindexed
    @Field(name = "keyboard_style_id")
    private Long keyboardStyleId;

    @Unindexed
    @Field(name = "ots_slot")
    private Integer otsSlot;

    @Unindexed
    private List<ConfigVoiceRecord> voices;

    @Unindexed
    private String tempo;

    @Unindexed
    private String registration;

    @Unindexed
    private String notes;

    @Unindexed
    private Date created;

    @Unindexed
    private Date modified;

    public SongArrangerConfig toDomain() {
        List<ConfigVoice> domainVoices = this.voices == null
                ? null
                : this.voices.stream().map(ConfigVoiceRecord::toDomain).collect(Collectors.toList());
        return SongArrangerConfig.builder()
                .id(this.id)
                .songId(this.songId)
                .keyboardId(this.keyboardId)
                .label(this.label)
                .isDefault(this.isDefault)
                .keyboardStyleId(this.keyboardStyleId)
                .otsSlot(this.otsSlot)
                .voices(domainVoices)
                .tempo(this.tempo)
                .registration(this.registration)
                .notes(this.notes)
                .created(this.created)
                .modified(this.modified)
                .build();
    }

    public static SongArrangerConfigRecord fromDomain(SongArrangerConfig config) {
        List<ConfigVoiceRecord> recordVoices = config.getVoices() == null
                ? null
                : config.getVoices().stream().map(ConfigVoiceRecord::fromDomain).collect(Collectors.toList());
        return SongArrangerConfigRecord.builder()
                .id(config.getId())
                .songId(config.getSongId())
                .keyboardId(config.getKeyboardId())
                .label(config.getLabel())
                .isDefault(config.isDefault())
                .keyboardStyleId(config.getKeyboardStyleId())
                .otsSlot(config.getOtsSlot())
                .voices(recordVoices)
                .tempo(config.getTempo())
                .registration(config.getRegistration())
                .notes(config.getNotes())
                .created(config.getCreated())
                .modified(config.getModified())
                .build();
    }
}
