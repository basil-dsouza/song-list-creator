package com.songlistcreator.appengine.domain;

import com.google.cloud.spring.data.datastore.core.mapping.Entity;
import com.google.cloud.spring.data.datastore.core.mapping.Field;
import com.google.cloud.spring.data.datastore.core.mapping.Unindexed;
import com.songlistcreator.core.domain.arranger.KeyboardStyle;
import com.songlistcreator.core.domain.arranger.OtsEntry;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;

import java.util.List;
import java.util.stream.Collectors;

@Entity(name = "keyboard_styles")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class KeyboardStyleRecord {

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
    @Field(name = "style_class")
    private String styleClass;

    @Unindexed
    private String genre;

    @Unindexed
    @Field(name = "sub_genre")
    private String subGenre;

    @Unindexed
    @Field(name = "time_sig")
    private String timeSig;

    @Unindexed
    private String feel;

    @Unindexed
    @Field(name = "default_bpm")
    private Integer defaultBpm;

    @Unindexed
    @Field(name = "bpm_min")
    private Integer bpmMin;

    @Unindexed
    @Field(name = "bpm_max")
    private Integer bpmMax;

    @Unindexed
    @Field(name = "energy_tags")
    private List<String> energyTags;

    @Unindexed
    private String notes;

    @Unindexed
    @Field(name = "ots_entries")
    private List<OtsEntryRecord> otsEntries;

    @Unindexed
    private boolean favorite;

    public KeyboardStyle toDomain() {
        List<OtsEntry> domainOts = this.otsEntries == null
                ? null
                : this.otsEntries.stream().map(OtsEntryRecord::toDomain).collect(Collectors.toList());
        return KeyboardStyle.builder()
                .id(this.id)
                .keyboardId(this.keyboardId)
                .slotNumber(this.slotNumber)
                .bankCategory(this.bankCategory)
                .bankPage(this.bankPage)
                .name(this.name)
                .styleClass(this.styleClass)
                .genre(this.genre)
                .subGenre(this.subGenre)
                .timeSig(this.timeSig)
                .feel(this.feel)
                .defaultBpm(this.defaultBpm)
                .bpmMin(this.bpmMin)
                .bpmMax(this.bpmMax)
                .energyTags(this.energyTags)
                .notes(this.notes)
                .otsEntries(domainOts)
                .favorite(this.favorite)
                .build();
    }

    public static KeyboardStyleRecord fromDomain(KeyboardStyle style) {
        List<OtsEntryRecord> recordOts = style.getOtsEntries() == null
                ? null
                : style.getOtsEntries().stream().map(OtsEntryRecord::fromDomain).collect(Collectors.toList());
        return KeyboardStyleRecord.builder()
                .id(style.getId())
                .keyboardId(style.getKeyboardId())
                .slotNumber(style.getSlotNumber())
                .bankCategory(style.getBankCategory())
                .bankPage(style.getBankPage())
                .name(style.getName())
                .styleClass(style.getStyleClass())
                .genre(style.getGenre())
                .subGenre(style.getSubGenre())
                .timeSig(style.getTimeSig())
                .feel(style.getFeel())
                .defaultBpm(style.getDefaultBpm())
                .bpmMin(style.getBpmMin())
                .bpmMax(style.getBpmMax())
                .energyTags(style.getEnergyTags())
                .notes(style.getNotes())
                .otsEntries(recordOts)
                .favorite(style.isFavorite())
                .build();
    }
}
