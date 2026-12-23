package com.songlistcreator.appengine.domain;

import com.google.cloud.spring.data.datastore.core.mapping.Entity;
import com.google.cloud.spring.data.datastore.core.mapping.Field;
import com.google.cloud.spring.data.datastore.core.mapping.Unindexed;
import com.songlistcreator.core.domain.arranger.Keyboard;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;

import java.util.Date;
import java.util.List;

@Entity(name = "keyboards")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class KeyboardRecord {

    @Id
    private Long id;

    @Unindexed
    private String manufacturer;

    private String model;

    @Unindexed
    private String series;

    @Unindexed
    @Field(name = "reference_url")
    private String referenceUrl;

    @Unindexed
    private String notes;

    @Unindexed
    @Field(name = "style_sections")
    private List<String> styleSections;

    @Unindexed
    @Field(name = "ots_count")
    private Integer otsCount;

    @Unindexed
    @Field(name = "voice_parts")
    private List<String> voiceParts;

    @Unindexed
    private Date created;

    @Unindexed
    private Date modified;

    public Keyboard toDomain() {
        return Keyboard.builder()
                .id(this.id)
                .manufacturer(this.manufacturer)
                .model(this.model)
                .series(this.series)
                .referenceUrl(this.referenceUrl)
                .notes(this.notes)
                .styleSections(this.styleSections)
                .otsCount(this.otsCount)
                .voiceParts(this.voiceParts)
                .created(this.created)
                .modified(this.modified)
                .build();
    }

    public static KeyboardRecord fromDomain(Keyboard keyboard) {
        return KeyboardRecord.builder()
                .id(keyboard.getId())
                .manufacturer(keyboard.getManufacturer())
                .model(keyboard.getModel())
                .series(keyboard.getSeries())
                .referenceUrl(keyboard.getReferenceUrl())
                .notes(keyboard.getNotes())
                .styleSections(keyboard.getStyleSections())
                .otsCount(keyboard.getOtsCount())
                .voiceParts(keyboard.getVoiceParts())
                .created(keyboard.getCreated())
                .modified(keyboard.getModified())
                .build();
    }
}
