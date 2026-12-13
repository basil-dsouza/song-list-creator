package com.songlistcreator.core.domain.user;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AllowedUser {
    private String email;
    private String note;
    private String addedBy;
    private Date addedAt;
}
