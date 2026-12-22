package com.songlistcreator.appengine.security;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.songlistcreator.core.application.user.EmailNormalizer;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class GoogleTokenVerifierService {

    private final AuthProperties authProperties;
    private volatile String cachedClientId;
    private volatile GoogleIdTokenVerifier cachedVerifier;

    public boolean isConfigured() {
        return authProperties.getGoogleClientId() != null && !authProperties.getGoogleClientId().isBlank();
    }

    private GoogleIdTokenVerifier getOrCreateVerifier() {
        String clientId = authProperties.getGoogleClientId().trim();
        GoogleIdTokenVerifier verifier = cachedVerifier;
        if (verifier != null && clientId.equals(cachedClientId)) {
            return verifier;
        }
        synchronized (this) {
            if (cachedVerifier != null && clientId.equals(cachedClientId)) {
                return cachedVerifier;
            }
            cachedVerifier = new GoogleIdTokenVerifier.Builder(
                    new NetHttpTransport(), GsonFactory.getDefaultInstance())
                    .setAudience(Collections.singletonList(clientId))
                    .build();
            cachedClientId = clientId;
            return cachedVerifier;
        }
    }

    public Optional<VerifiedGoogleUser> verifyIdToken(String idTokenString) {
        if (!isConfigured() || idTokenString == null || idTokenString.isBlank()) {
            return Optional.empty();
        }
        try {
            GoogleIdToken idToken = getOrCreateVerifier().verify(idTokenString);
            if (idToken == null) {
                return Optional.empty();
            }
            GoogleIdToken.Payload payload = idToken.getPayload();
            if (!Boolean.TRUE.equals(payload.getEmailVerified())) {
                log.warn("Rejected Google login with unverified email");
                return Optional.empty();
            }
            String email = EmailNormalizer.normalize(payload.getEmail());
            if (email == null) {
                return Optional.empty();
            }
            String name = payload.get("name") instanceof String s ? s : email;
            String picture = payload.get("picture") instanceof String s ? s : null;
            return Optional.of(new VerifiedGoogleUser(email, name, picture));
        } catch (Exception e) {
            log.warn("Failed to verify Google ID token: {}", e.getMessage());
            return Optional.empty();
        }
    }

    @Data
    @AllArgsConstructor
    public static class VerifiedGoogleUser {
        private String email;
        private String name;
        private String picture;
    }
}
