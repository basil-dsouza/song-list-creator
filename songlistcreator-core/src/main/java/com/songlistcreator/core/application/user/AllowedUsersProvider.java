package com.songlistcreator.core.application.user;

import com.songlistcreator.core.domain.user.AllowedUser;
import com.songlistcreator.core.domain.user.AllowedUserRepository;
import lombok.RequiredArgsConstructor;

import java.util.Comparator;
import java.util.List;

@RequiredArgsConstructor
public class AllowedUsersProvider {

    private final AllowedUserRepository allowedUserRepository;

    public List<AllowedUser> listAllowedUsers() {
        return allowedUserRepository.findAll().stream()
                .sorted(Comparator.comparing(
                        u -> u.getEmail() != null ? u.getEmail() : "",
                        String.CASE_INSENSITIVE_ORDER))
                .toList();
    }
}
