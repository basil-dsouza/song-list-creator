package com.songlistcreator.core.application.user;

import com.songlistcreator.core.domain.user.AllowedUserRepository;
import com.songlistcreator.core.domain.user.UserRole;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public class UserRoleResolver {

    private final Set<String> adminEmails;
    private final AllowedUserRepository allowedUserRepository;

    public UserRoleResolver(Collection<String> configuredAdminEmails, AllowedUserRepository allowedUserRepository) {
        Set<String> normalized = new TreeSet<>();
        if (configuredAdminEmails != null) {
            for (String email : configuredAdminEmails) {
                String norm = EmailNormalizer.normalize(email);
                if (norm != null) {
                    normalized.add(norm);
                }
            }
        }
        this.adminEmails = Collections.unmodifiableSet(normalized);
        this.allowedUserRepository = allowedUserRepository;
    }

    public UserRole resolveRole(String email) {
        String normalized = EmailNormalizer.normalize(email);
        if (normalized == null) {
            return UserRole.ANONYMOUS;
        }
        if (adminEmails.contains(normalized)) {
            return UserRole.ADMIN;
        }
        if (allowedUserRepository.findByEmail(normalized).isPresent()) {
            return UserRole.EDITOR;
        }
        return UserRole.VIEWER;
    }

    public List<String> getAdminEmails() {
        return new ArrayList<>(adminEmails);
    }
}
