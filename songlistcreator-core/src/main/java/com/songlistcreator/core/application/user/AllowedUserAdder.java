package com.songlistcreator.core.application.user;

import com.songlistcreator.core.domain.user.AllowedUser;
import com.songlistcreator.core.domain.user.AllowedUserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.Date;
import java.util.Optional;

@Slf4j
@RequiredArgsConstructor
public class AllowedUserAdder {

    private final AllowedUserRepository allowedUserRepository;

    public AllowedUser addAllowedUser(String email, String note, String addedBy) {
        String normalizedEmail = EmailNormalizer.normalizeAndValidate(email);
        String trimmedNote = note == null || note.trim().isEmpty() ? null : note.trim();
        String normalizedAddedBy = EmailNormalizer.normalize(addedBy);

        Optional<AllowedUser> existingOpt = allowedUserRepository.findByEmail(normalizedEmail);
        Date addedAt = existingOpt.map(AllowedUser::getAddedAt).orElseGet(Date::new);

        AllowedUser user = AllowedUser.builder()
                .email(normalizedEmail)
                .note(trimmedNote)
                .addedBy(normalizedAddedBy)
                .addedAt(addedAt)
                .build();

        AllowedUser saved = allowedUserRepository.save(user);
        log.info("Allowlisted user [Email='{}', AddedBy='{}']", saved.getEmail(), saved.getAddedBy());
        return saved;
    }
}
