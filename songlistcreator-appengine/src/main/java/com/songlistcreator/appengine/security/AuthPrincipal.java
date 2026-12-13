package com.songlistcreator.appengine.security;

import com.songlistcreator.core.domain.user.UserRole;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthPrincipal {
    private String email;
    private String name;
    private String picture;
    private UserRole role;
}
