package com.songlistcreator.core.domain.user;

import java.util.List;
import java.util.Optional;

public interface AllowedUserRepository {
    AllowedUser save(AllowedUser allowedUser);
    Optional<AllowedUser> findByEmail(String email);
    List<AllowedUser> findAll();
    void deleteByEmail(String email);
}
