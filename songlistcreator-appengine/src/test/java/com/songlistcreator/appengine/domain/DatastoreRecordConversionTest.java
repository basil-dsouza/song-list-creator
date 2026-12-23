package com.songlistcreator.appengine.domain;

import com.google.cloud.datastore.Entity;
import com.google.cloud.datastore.EntityValue;
import com.google.cloud.datastore.FullEntity;
import com.google.cloud.datastore.IncompleteKey;
import com.google.cloud.datastore.Key;
import com.google.cloud.datastore.KeyFactory;
import com.google.cloud.datastore.ListValue;
import com.google.cloud.datastore.Value;
import com.google.cloud.spring.data.datastore.core.convert.DefaultDatastoreEntityConverter;
import com.google.cloud.spring.data.datastore.core.convert.ObjectToKeyFactory;
import com.google.cloud.spring.data.datastore.core.mapping.DatastoreMappingContext;
import com.google.cloud.spring.data.datastore.core.mapping.DatastorePersistentEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DatastoreRecordConversionTest {

    private DefaultDatastoreEntityConverter converter;
    private ObjectToKeyFactory objectToKeyFactory;

    @BeforeEach
    void setUp() {
        DatastoreMappingContext mappingContext = new DatastoreMappingContext();
        objectToKeyFactory = new ObjectToKeyFactory() {
            @Override
            public IncompleteKey getIncompleteKey(String kindName) {
                return new KeyFactory("test-project").setKind(kindName).newKey();
            }

            @Override
            public Key getKeyFromId(Object id, String kindName) {
                KeyFactory keyFactory = new KeyFactory("test-project").setKind(kindName);
                if (id instanceof Long longId) {
                    return keyFactory.newKey(longId);
                }
                if (id instanceof String stringId) {
                    return keyFactory.newKey(stringId);
                }
                throw new IllegalArgumentException("Unsupported id type: " + id);
            }

            @Override
            public Key getKeyFromObject(Object o, DatastorePersistentEntity persistentEntity) {
                throw new UnsupportedOperationException();
            }

            @Override
            public Key allocateKeyForObject(Object o, DatastorePersistentEntity persistentEntity, Key... keys) {
                throw new UnsupportedOperationException();
            }
        };
        converter = new DefaultDatastoreEntityConverter(mappingContext, objectToKeyFactory);
    }

    @Test
    void songArrangerConfigRecordRoundTripWithVoices() {
        Date now = new Date(1734100000000L);
        SongArrangerConfigRecord original = SongArrangerConfigRecord.builder()
                .id(101L)
                .songId(42L)
                .keyboardId(7L)
                .label("Main Live Setup")
                .isDefault(true)
                .keyboardStyleId(55L)
                .otsSlot(2)
                .voices(List.of(
                        ConfigVoiceRecord.builder()
                                .part("R1")
                                .voiceId(3001L)
                                .voiceName("Concert Grand")
                                .build(),
                        ConfigVoiceRecord.builder()
                                .part("R2")
                                .voiceId(null)
                                .voiceName("Warm Pad")
                                .build()
                ))
                .tempo("92 BPM")
                .registration("Bank 1 #3")
                .notes("Use sustain pedal")
                .created(now)
                .modified(now)
                .build();

        Entity entity = writeEntity("song_arranger_configs", original.getId(), original);

        Value<?> voicesValue = entity.getValue("voices");
        assertThat(voicesValue).isInstanceOf(ListValue.class);
        List<? extends Value<?>> voiceItems = ((ListValue) voicesValue).get();
        assertThat(voiceItems).hasSize(2);
        for (Value<?> item : voiceItems) {
            assertThat(item).isInstanceOf(EntityValue.class);
            FullEntity<?> embedded = ((EntityValue) item).get();
            assertThat(embedded.getValue("part").excludeFromIndexes()).isTrue();
            assertThat(embedded.getValue("voice_id").excludeFromIndexes()).isTrue();
            assertThat(embedded.getValue("voice_name").excludeFromIndexes()).isTrue();
        }

        SongArrangerConfigRecord restored = converter.read(SongArrangerConfigRecord.class, entity);
        assertThat(restored).isEqualTo(original);
    }

    @Test
    void songArrangerConfigRecordWithEmptyAndNullVoices() {
        SongArrangerConfigRecord emptyVoices = SongArrangerConfigRecord.builder()
                .id(102L)
                .songId(42L)
                .keyboardId(7L)
                .voices(List.of())
                .build();

        Entity emptyEntity = writeEntity("song_arranger_configs", emptyVoices.getId(), emptyVoices);
        SongArrangerConfigRecord restoredEmpty = converter.read(SongArrangerConfigRecord.class, emptyEntity);
        assertThat(restoredEmpty.getVoices()).isEmpty();
        assertThat(restoredEmpty.getId()).isEqualTo(102L);

        SongArrangerConfigRecord nullVoices = SongArrangerConfigRecord.builder()
                .id(103L)
                .songId(42L)
                .keyboardId(7L)
                .voices(null)
                .build();

        Entity nullEntity = writeEntity("song_arranger_configs", nullVoices.getId(), nullVoices);
        SongArrangerConfigRecord restoredNull = converter.read(SongArrangerConfigRecord.class, nullEntity);
        assertThat(restoredNull.getVoices()).isNull();
        assertThat(restoredNull.getId()).isEqualTo(103L);
    }

    @Test
    void keyboardStyleRecordRoundTripWithOtsEntries() {
        KeyboardStyleRecord original = KeyboardStyleRecord.builder()
                .id(201L)
                .keyboardId(7L)
                .slotNumber(12)
                .bankCategory("Ballad")
                .bankPage(2)
                .name("8Beat Ballad")
                .styleClass("Pro")
                .genre("Pop")
                .subGenre("Soft Pop")
                .timeSig("4/4")
                .feel("Straight")
                .defaultBpm(78)
                .bpmMin(65)
                .bpmMax(95)
                .energyTags(List.of("warm", "acoustic"))
                .notes("Good for worship ballads")
                .otsEntries(List.of(
                        OtsEntryRecord.builder()
                                .slot(1)
                                .part("R1")
                                .voiceId(4001L)
                                .voiceName("Sweet Flute")
                                .build(),
                        OtsEntryRecord.builder()
                                .slot(2)
                                .part("R2")
                                .voiceId(null)
                                .voiceName("String Ensemble")
                                .build()
                ))
                .favorite(true)
                .build();

        Entity entity = writeEntity("keyboard_styles", original.getId(), original);

        Value<?> otsValue = entity.getValue("ots_entries");
        assertThat(otsValue).isInstanceOf(ListValue.class);
        List<? extends Value<?>> otsItems = ((ListValue) otsValue).get();
        assertThat(otsItems).hasSize(2);
        for (Value<?> item : otsItems) {
            assertThat(item).isInstanceOf(EntityValue.class);
            FullEntity<?> embedded = ((EntityValue) item).get();
            assertThat(embedded.getValue("slot").excludeFromIndexes()).isTrue();
            assertThat(embedded.getValue("part").excludeFromIndexes()).isTrue();
            assertThat(embedded.getValue("voice_id").excludeFromIndexes()).isTrue();
            assertThat(embedded.getValue("voice_name").excludeFromIndexes()).isTrue();
        }

        KeyboardStyleRecord restored = converter.read(KeyboardStyleRecord.class, entity);
        assertThat(restored).isEqualTo(original);
    }

    @Test
    void otherDatastoreRecordsRoundTrip() {
        Date now = new Date(1734100000000L);

        SongRecord song = SongRecord.builder()
                .id(1L)
                .userId("default-user")
                .title("Amazing Grace")
                .artist("Traditional")
                .lyrics("[C]Amazing [F]grace")
                .genre("Hymn")
                .key("C")
                .timeSignature("3/4")
                .tempo("72")
                .rhythm("Waltz")
                .referenceUrl("https://example.com")
                .tags(List.of("hymn", "classic"))
                .created(now)
                .modified(now)
                .createdBy("editor@example.com")
                .modifiedBy("editor@example.com")
                .build();
        assertThat(converter.read(SongRecord.class, writeEntity("songs", song.getId(), song))).isEqualTo(song);

        SetListRecord setList = SetListRecord.builder()
                .id(2L)
                .userId("default-user")
                .name("Sunday Morning")
                .keyboardId(7L)
                .songIds(List.of(1L, 3L))
                .transpositions(List.of(0, 2))
                .arrangerConfigIds(List.of(101L, 0L))
                .createdBy("editor@example.com")
                .modifiedBy("editor@example.com")
                .build();
        Entity setListEntity = writeEntity("setlists", setList.getId(), setList);
        assertThat(setListEntity.getValue("userId").excludeFromIndexes()).isFalse();
        for (String field : List.of("songIds", "transpositions", "arranger_config_ids")) {
            Value<?> listVal = setListEntity.getValue(field);
            assertThat(listVal).isInstanceOf(ListValue.class);
            for (Value<?> item : ((ListValue) listVal).get()) {
                assertThat(item.excludeFromIndexes()).as("field %s item", field).isTrue();
            }
        }
        assertThat(converter.read(SetListRecord.class, setListEntity)).isEqualTo(setList);

        KeyboardRecord keyboard = KeyboardRecord.builder()
                .id(7L)
                .manufacturer("Yamaha")
                .model("SX900")
                .series("PSR")
                .referenceUrl("https://example.com/sx900")
                .notes("Primary arranger")
                .styleSections(List.of("Main A", "Main B", "Main C", "Main D"))
                .otsCount(4)
                .voiceParts(List.of("R1", "R2", "R3", "Left"))
                .created(now)
                .modified(now)
                .build();
        Entity kbEntity = writeEntity("keyboards", keyboard.getId(), keyboard);
        assertThat(kbEntity.getValue("ots_count").excludeFromIndexes()).isTrue();
        for (String field : List.of("style_sections", "voice_parts")) {
            Value<?> listVal = kbEntity.getValue(field);
            assertThat(listVal).isInstanceOf(ListValue.class);
            for (Value<?> item : ((ListValue) listVal).get()) {
                assertThat(item.excludeFromIndexes()).as("field %s item", field).isTrue();
            }
        }
        assertThat(converter.read(KeyboardRecord.class, kbEntity)).isEqualTo(keyboard);

        VoiceRecord voice = VoiceRecord.builder()
                .id(3001L)
                .keyboardId(7L)
                .slotNumber(1)
                .bankCategory("Piano")
                .bankPage(1)
                .name("Concert Grand")
                .voiceType("S.Art")
                .tags(List.of("piano", "bright"))
                .notes("Main acoustic piano")
                .favorite(true)
                .build();
        assertThat(converter.read(VoiceRecord.class, writeEntity("voices", voice.getId(), voice))).isEqualTo(voice);

        AllowedUserRecord allowedUser = AllowedUserRecord.builder()
                .email("editor@example.com")
                .note("Band leader")
                .addedBy("admin@example.com")
                .addedAt(now)
                .build();
        assertThat(converter.read(AllowedUserRecord.class, writeEntity("allowed_users", allowedUser.getEmail(), allowedUser)))
                .isEqualTo(allowedUser);
    }

    private Entity writeEntity(String kind, Object id, Object record) {
        Key key = objectToKeyFactory.getKeyFromId(id, kind);
        Entity.Builder builder = Entity.newBuilder(key);
        converter.write(record, builder);
        return builder.build();
    }
}
