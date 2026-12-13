package com.songlistcreator.appengine.domain;

import com.google.cloud.spring.data.datastore.core.mapping.Entity;
import com.google.cloud.spring.data.datastore.core.mapping.Field;
import com.songlistcreator.core.domain.arranger.OtsEntry;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OtsEntryRecord {
    private int slot;
    private String part;

    @Field(name = "voice_id")
    private Long voiceId;

    @Field(name = "voice_name")
    private String voiceName;

    public OtsEntry toDomain() {
        return OtsEntry.builder()
                .slot(this.slot)
                .part(this.part)
                .voiceId(this.voiceId)
                .voiceName(this.voiceName)
                .build();
    }

    public static OtsEntryRecord fromDomain(OtsEntry entry) {
        return OtsEntryRecord.builder()
                .slot(entry.getSlot())
                .part(entry.getPart())
                .voiceId(entry.getVoiceId())
                .voiceName(entry.getVoiceName())
                .build();
    }
}
