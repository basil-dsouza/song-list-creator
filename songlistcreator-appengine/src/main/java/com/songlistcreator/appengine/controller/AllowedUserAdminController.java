package com.songlistcreator.appengine.controller;

import com.songlistcreator.appengine.security.CurrentUserHelper;
import com.songlistcreator.core.application.user.AllowedUserAdder;
import com.songlistcreator.core.application.user.AllowedUserRemover;
import com.songlistcreator.core.application.user.AllowedUsersProvider;
import com.songlistcreator.core.application.user.UserRoleResolver;
import com.songlistcreator.core.domain.user.AllowedUser;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/allowed-users")
@RequiredArgsConstructor
public class AllowedUserAdminController {

    private final AllowedUsersProvider allowedUsersProvider;
    private final AllowedUserAdder allowedUserAdder;
    private final AllowedUserRemover allowedUserRemover;
    private final UserRoleResolver userRoleResolver;

    @GetMapping
    public Map<String, Object> listAllowedUsers() {
        List<String> adminEmails = userRoleResolver.getAdminEmails();
        List<AllowedUser> allowedUsers = allowedUsersProvider.listAllowedUsers();
        return Map.of(
                "adminEmails", adminEmails,
                "allowedUsers", allowedUsers
        );
    }

    @PostMapping
    public ResponseEntity<?> addAllowedUser(@RequestBody AddAllowedUserRequest request) {
        if (request == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Request body is required"));
        }
        try {
            String actor = CurrentUserHelper.getCurrentUserEmail();
            AllowedUser saved = allowedUserAdder.addAllowedUser(request.getEmail(), request.getNote(), actor);
            return ResponseEntity.ok(saved);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @DeleteMapping
    public ResponseEntity<Void> removeAllowedUser(@RequestParam String email) {
        boolean removed = allowedUserRemover.removeAllowedUser(email);
        return removed ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }

    @Data
    public static class AddAllowedUserRequest {
        private String email;
        private String note;
    }
}
