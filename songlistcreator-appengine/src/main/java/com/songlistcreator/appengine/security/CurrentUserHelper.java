package com.songlistcreator.appengine.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class CurrentUserHelper {

    private CurrentUserHelper() {
    }

    public static AuthPrincipal getCurrentPrincipal() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AuthPrincipal principal) {
            return principal;
        }
        return null;
    }

    public static String getCurrentUserEmail() {
        AuthPrincipal principal = getCurrentPrincipal();
        return principal != null ? principal.getEmail() : null;
    }
}
