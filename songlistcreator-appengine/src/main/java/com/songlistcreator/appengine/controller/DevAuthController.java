package com.songlistcreator.appengine.controller;

import com.songlistcreator.appengine.security.AuthProperties;
import com.songlistcreator.appengine.security.JwtCookieService;
import com.songlistcreator.core.application.user.AllowedUserAdder;
import com.songlistcreator.core.application.user.AllowedUserRemover;
import com.songlistcreator.core.application.user.EmailNormalizer;
import com.songlistcreator.core.application.user.UserRoleResolver;
import com.songlistcreator.core.domain.user.UserRole;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@Profile("local")
@RequiredArgsConstructor
public class DevAuthController {

    private final AuthProperties authProperties;
    private final JwtCookieService jwtCookieService;
    private final UserRoleResolver userRoleResolver;
    private final AllowedUserAdder allowedUserAdder;
    private final AllowedUserRemover allowedUserRemover;

    @PostMapping("/dev-login")
    public ResponseEntity<?> devLogin(@RequestBody(required = false) DevLoginRequest request) {
        if (!authProperties.isDevMode()) {
            return ResponseEntity.notFound().build();
        }
        String requestedRole = request != null && request.getRole() != null
                ? request.getRole().trim().toUpperCase()
                : "ADMIN";

        UserRole targetRole;
        try {
            targetRole = UserRole.valueOf(requestedRole);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", "Unknown role: " + requestedRole));
        }

        if (targetRole == UserRole.ANONYMOUS) {
            ResponseCookie cookie = jwtCookieService.createDevAnonymousCookie();
            return ResponseEntity.ok()
                    .header(HttpHeaders.SET_COOKIE, cookie.toString())
                    .body(AuthController.anonymousResponse(authProperties));
        }

        String defaultEmail = switch (targetRole) {
            case ADMIN -> "admin@local.dev";
            case EDITOR -> "editor@local.dev";
            case VIEWER -> "viewer@local.dev";
            case ANONYMOUS -> null;
        };
        String defaultName = switch (targetRole) {
            case ADMIN -> "Local Admin";
            case EDITOR -> "Local Editor";
            case VIEWER -> "Local Viewer";
            case ANONYMOUS -> null;
        };

        String email = EmailNormalizer.normalize(request != null ? request.getEmail() : null);
        if (email == null) {
            email = defaultEmail;
        }
        String name = request != null && request.getName() != null && !request.getName().isBlank()
                ? request.getName().trim()
                : defaultName;

        if (targetRole == UserRole.EDITOR && userRoleResolver.resolveRole(email) == UserRole.VIEWER) {
            allowedUserAdder.addAllowedUser(email, "Local Dev Editor", "admin@local.dev");
        } else if (targetRole == UserRole.VIEWER) {
            allowedUserRemover.removeAllowedUser(email);
        }

        UserRole resolvedRole = userRoleResolver.resolveRole(email);
        ResponseCookie cookie = jwtCookieService.createSessionCookie(email, name, null);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(AuthController.statusResponse(true, email, name, null, resolvedRole, authProperties));
    }

    @Data
    public static class DevLoginRequest {
        private String role;
        private String email;
        private String name;
    }
}
