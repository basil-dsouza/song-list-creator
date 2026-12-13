package com.songlistcreator.appengine.domain;

import com.google.cloud.spring.data.datastore.core.mapping.Entity;
import com.google.cloud.spring.data.datastore.core.mapping.Field;
import com.songlistcreator.core.domain.song.ConfigVoice;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConfigVoiceRecord {
    private String part;

    @Field(name = "voice_id")
    private Long voiceId;

    @Field(name = "voice_name")
    private String voiceName;

    public ConfigVoice toDomain() {
        return ConfigVoice.builder()
                .part(this.part)
                .voiceId(this.voiceId)
                .voiceName(this.voiceName)
                .build();
    }

    public static ConfigVoiceRecord fromDomain(ConfigVoice voice) {
        return ConfigVoiceRecord.builder()
                .part(voice.getPart())
                .voiceId(voice.getVoiceId())
                .voiceName(voice.getVoiceName())
                .build();
    }
}
