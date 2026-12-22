package com.songlistcreator.appengine.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AuthConfigurationValidatorTest {

    @Test
    void rejectsDevModeOutsideLocalProfile() {
        AuthProperties props = new AuthProperties();
        props.setDevMode(true);
        MockEnvironment env = new MockEnvironment();

        AuthConfigurationValidator validator = new AuthConfigurationValidator(props, env);
        assertThatThrownBy(validator::validate)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("local");
    }

    @Test
    void allowsDevModeInLocalProfile() {
        AuthProperties props = new AuthProperties();
        props.setDevMode(true);
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("local");

        AuthConfigurationValidator validator = new AuthConfigurationValidator(props, env);
        assertThatCode(validator::validate).doesNotThrowAnyException();
    }

    @Test
    void rejectsBlankOrShortJwtSecretWhenDevModeDisabled() {
        MockEnvironment env = new MockEnvironment();

        AuthProperties blankProps = new AuthProperties();
        blankProps.setDevMode(false);
        blankProps.setJwtSecret("   ");
        assertThatThrownBy(() -> new AuthConfigurationValidator(blankProps, env).validate())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("32");

        AuthProperties shortProps = new AuthProperties();
        shortProps.setDevMode(false);
        shortProps.setJwtSecret("too-short-secret");
        assertThatThrownBy(() -> new AuthConfigurationValidator(shortProps, env).validate())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("32");
    }

    @Test
    void acceptsStrongJwtSecretWhenDevModeDisabled() {
        AuthProperties props = new AuthProperties();
        props.setDevMode(false);
        props.setJwtSecret("a-very-strong-production-secret-at-least-32-bytes");
        MockEnvironment env = new MockEnvironment();

        assertThatCode(() -> new AuthConfigurationValidator(props, env).validate())
                .doesNotThrowAnyException();
    }
}
