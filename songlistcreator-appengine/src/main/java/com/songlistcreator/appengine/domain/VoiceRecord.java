package com.songlistcreator.appengine.domain;

import com.google.cloud.spring.data.datastore.core.mapping.Entity;
import com.google.cloud.spring.data.datastore.core.mapping.Field;
import com.google.cloud.spring.data.datastore.core.mapping.Unindexed;
import com.songlistcreator.core.domain.arranger.Voice;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;

import java.util.List;

@Entity(name = "voices")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VoiceRecord {

    @Id
    private Long id;

    @Field(name = "keyboard_id")
    private Long keyboardId;

    @Unindexed
    @Field(name = "slot_number")
    private Integer slotNumber;

    @Unindexed
    @Field(name = "bank_category")
    private String bankCategory;

    @Unindexed
    @Field(name = "bank_page")
    private Integer bankPage;

    @Unindexed
    private String name;

    @Unindexed
    @Field(name = "voice_type")
    private String voiceType;

    @Unindexed
    private List<String> tags;

    @Unindexed
    private String notes;

    @Unindexed
    private boolean favorite;

    public Voice toDomain() {
        return Voice.builder()
                .id(this.id)
                .keyboardId(this.keyboardId)
                .slotNumber(this.slotNumber)
                .bankCategory(this.bankCategory)
                .bankPage(this.bankPage)
                .name(this.name)
                .voiceType(this.voiceType)
                .tags(this.tags)
                .notes(this.notes)
                .favorite(this.favorite)
                .build();
    }

    public static VoiceRecord fromDomain(Voice voice) {
        return VoiceRecord.builder()
                .id(voice.getId())
                .keyboardId(voice.getKeyboardId())
                .slotNumber(voice.getSlotNumber())
                .bankCategory(voice.getBankCategory())
                .bankPage(voice.getBankPage())
                .name(voice.getName())
                .voiceType(voice.getVoiceType())
                .tags(voice.getTags())
                .notes(voice.getNotes())
                .favorite(voice.isFavorite())
                .build();
    }
}
