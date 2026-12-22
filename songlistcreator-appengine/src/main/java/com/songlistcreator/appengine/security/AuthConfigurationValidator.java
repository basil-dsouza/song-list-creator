package com.songlistcreator.appengine.security;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

@Component
@RequiredArgsConstructor
public class AuthConfigurationValidator {

    static final int MIN_JWT_SECRET_BYTES = 32;

    private final AuthProperties authProperties;
    private final Environment environment;

    @PostConstruct
    public void validate() {
        if (authProperties.isDevMode() && !environment.acceptsProfiles(Profiles.of("local"))) {
            throw new IllegalStateException("app.auth.dev-mode=true is only allowed when the 'local' profile is active.");
        }
        if (!authProperties.isDevMode()) {
            String secret = authProperties.getJwtSecret();
            if (secret == null || secret.isBlank() || secret.getBytes(StandardCharsets.UTF_8).length < MIN_JWT_SECRET_BYTES) {
                throw new IllegalStateException(
                        "app.auth.jwt-secret must be configured with at least " + MIN_JWT_SECRET_BYTES
                                + " bytes when app.auth.dev-mode=false."
                );
            }
        }
    }
}
