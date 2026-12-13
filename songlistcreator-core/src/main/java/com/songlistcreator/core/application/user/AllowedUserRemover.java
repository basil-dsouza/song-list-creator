package com.songlistcreator.core.application.user;

import com.songlistcreator.core.domain.user.AllowedUserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
public class AllowedUserRemover {

    private final AllowedUserRepository allowedUserRepository;

    public boolean removeAllowedUser(String email) {
        String normalizedEmail = EmailNormalizer.normalize(email);
        if (normalizedEmail == null) {
            return false;
        }
        if (allowedUserRepository.findByEmail(normalizedEmail).isEmpty()) {
            return false;
        }
        allowedUserRepository.deleteByEmail(normalizedEmail);
        log.info("Removed allowlisted user [Email='{}']", normalizedEmail);
        return true;
    }
}
