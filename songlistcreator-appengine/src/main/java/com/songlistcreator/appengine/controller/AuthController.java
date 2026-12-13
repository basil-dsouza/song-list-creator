package com.songlistcreator.appengine.controller;

import com.songlistcreator.appengine.security.AuthPrincipal;
import com.songlistcreator.appengine.security.AuthProperties;
import com.songlistcreator.appengine.security.CurrentUserHelper;
import com.songlistcreator.appengine.security.GoogleTokenVerifierService;
import com.songlistcreator.appengine.security.JwtCookieService;
import com.songlistcreator.core.application.user.UserRoleResolver;
import com.songlistcreator.core.domain.user.UserRole;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthProperties authProperties;
    private final GoogleTokenVerifierService googleTokenVerifierService;
    private final JwtCookieService jwtCookieService;
    private final UserRoleResolver userRoleResolver;

    @GetMapping("/me")
    public AuthStatusResponse getMe() {
        AuthPrincipal principal = CurrentUserHelper.getCurrentPrincipal();
        if (principal == null) {
            return anonymousResponse(authProperties);
        }
        return statusResponse(
                true,
                principal.getEmail(),
                principal.getName(),
                principal.getPicture(),
                principal.getRole(),
                authProperties);
    }

    @PostMapping("/google")
    public ResponseEntity<?> loginWithGoogle(@RequestBody Map<String, String> body) {
        if (!googleTokenVerifierService.isConfigured()) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("error", "Google Sign-In is not configured on this server"));
        }
        String credential = body != null ? body.get("credential") : null;
        Optional<GoogleTokenVerifierService.VerifiedGoogleUser> verifiedOpt =
                googleTokenVerifierService.verifyIdToken(credential);
        if (verifiedOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Invalid or expired Google credential"));
        }
        GoogleTokenVerifierService.VerifiedGoogleUser verified = verifiedOpt.get();
        UserRole role = userRoleResolver.resolveRole(verified.getEmail());
        ResponseCookie cookie = jwtCookieService.createSessionCookie(
                verified.getEmail(), verified.getName(), verified.getPicture());

        AuthStatusResponse responseBody = statusResponse(
                true,
                verified.getEmail(),
                verified.getName(),
                verified.getPicture(),
                role,
                authProperties);

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(responseBody);
    }

    @PostMapping("/logout")
    public ResponseEntity<AuthStatusResponse> logout() {
        ResponseCookie cookie = authProperties.isDevMode()
                ? jwtCookieService.createDevAnonymousCookie()
                : jwtCookieService.createClearCookie();
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(anonymousResponse(authProperties));
    }

    public static AuthStatusResponse anonymousResponse(AuthProperties props) {
        return statusResponse(false, null, null, null, UserRole.ANONYMOUS, props);
    }

    public static AuthStatusResponse statusResponse(
            boolean authenticated,
            String email,
            String name,
            String picture,
            UserRole role,
            AuthProperties props) {
        String clientId = props.getGoogleClientId() != null ? props.getGoogleClientId().trim() : "";
        return AuthStatusResponse.builder()
                .authenticated(authenticated)
                .email(email)
                .name(name)
                .picture(picture)
                .role(role.name())
                .devMode(props.isDevMode())
                .googleClientId(clientId.isEmpty() ? null : clientId)
                .build();
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AuthStatusResponse {
        private boolean authenticated;
        private String email;
        private String name;
        private String picture;
        private String role;
        private boolean devMode;
        private String googleClientId;
    }
}
