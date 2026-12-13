package com.songlistcreator.appengine.domain;

import com.google.cloud.spring.data.datastore.core.mapping.Entity;
import com.google.cloud.spring.data.datastore.core.mapping.Field;
import com.google.cloud.spring.data.datastore.core.mapping.Unindexed;
import com.songlistcreator.core.domain.user.AllowedUser;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;

import java.util.Date;

@Entity(name = "allowed_users")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AllowedUserRecord {

    @Id
    private String email;

    @Unindexed
    private String note;

    @Unindexed
    @Field(name = "added_by")
    private String addedBy;

    @Field(name = "added_at")
    private Date addedAt;

    public AllowedUser toDomain() {
        return AllowedUser.builder()
                .email(this.email)
                .note(this.note)
                .addedBy(this.addedBy)
                .addedAt(this.addedAt)
                .build();
    }

    public static AllowedUserRecord fromDomain(AllowedUser user) {
        return AllowedUserRecord.builder()
                .email(user.getEmail())
                .note(user.getNote())
                .addedBy(user.getAddedBy())
                .addedAt(user.getAddedAt())
                .build();
    }
}
