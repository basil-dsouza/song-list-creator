package com.songlistcreator.appengine.security;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class JwtCookieService {

    public static final String COOKIE_NAME = "slc_auth";
    private static final String HMAC_ALGO = "HmacSHA256";
    private static final String HEADER_B64 = Base64.getUrlEncoder().withoutPadding()
            .encodeToString("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));

    private final AuthProperties authProperties;
    private final ObjectMapper objectMapper;

    public ResponseCookie createSessionCookie(String email, String name, String picture) {
        long now = Instant.now().getEpochSecond();
        long maxAgeSeconds = Duration.ofDays(Math.max(1, authProperties.getCookieMaxAgeDays())).getSeconds();
        TokenClaims claims = new TokenClaims(email, name, picture, false, now, now + maxAgeSeconds);
        String jwt = signToken(claims);
        return buildCookie(jwt, maxAgeSeconds);
    }

    public ResponseCookie createDevAnonymousCookie() {
        long now = Instant.now().getEpochSecond();
        long maxAgeSeconds = Duration.ofDays(Math.max(1, authProperties.getCookieMaxAgeDays())).getSeconds();
        TokenClaims claims = new TokenClaims(null, null, null, true, now, now + maxAgeSeconds);
        String jwt = signToken(claims);
        return buildCookie(jwt, maxAgeSeconds);
    }

    public ResponseCookie createClearCookie() {
        return buildCookie("", 0);
    }

    public String extractCookieToken(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (COOKIE_NAME.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    public TokenClaims parseAndVerify(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        String secret = authProperties.getJwtSecret();
        if (secret == null || secret.isBlank()) {
            log.warn("JWT verification rejected because app.auth.jwt-secret is not configured");
            return null;
        }
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            return null;
        }
        try {
            String signingInput = parts[0] + "." + parts[1];
            byte[] expectedSig = computeHmac(signingInput, secret);
            byte[] actualSig = Base64.getUrlDecoder().decode(parts[2]);
            if (!MessageDigest.isEqual(expectedSig, actualSig)) {
                return null;
            }
            byte[] headerBytes = Base64.getUrlDecoder().decode(parts[0]);
            Map<?, ?> header = objectMapper.readValue(headerBytes, Map.class);
            if (!"HS256".equals(header.get("alg"))) {
                return null;
            }
            byte[] payloadBytes = Base64.getUrlDecoder().decode(parts[1]);
            TokenClaims claims = objectMapper.readValue(payloadBytes, TokenClaims.class);
            long now = Instant.now().getEpochSecond();
            if (claims.getExp() <= now) {
                return null;
            }
            return claims;
        } catch (Exception e) {
            log.debug("Invalid auth cookie token: {}", e.getMessage());
            return null;
        }
    }

    private String signToken(TokenClaims claims) {
        String secret = authProperties.getJwtSecret();
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("app.auth.jwt-secret is not configured");
        }
        try {
            String payloadJson = objectMapper.writeValueAsString(claims);
            String payloadB64 = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(payloadJson.getBytes(StandardCharsets.UTF_8));
            String signingInput = HEADER_B64 + "." + payloadB64;
            String sigB64 = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(computeHmac(signingInput, secret));
            return signingInput + "." + sigB64;
        } catch (Exception e) {
            throw new IllegalStateException("Failed to sign auth token", e);
        }
    }

    private byte[] computeHmac(String input, String secret) throws Exception {
        Mac mac = Mac.getInstance(HMAC_ALGO);
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_ALGO));
        return mac.doFinal(input.getBytes(StandardCharsets.UTF_8));
    }

    private ResponseCookie buildCookie(String value, long maxAgeSeconds) {
        return ResponseCookie.from(COOKIE_NAME, value)
                .httpOnly(true)
                .secure(authProperties.isCookieSecure())
                .sameSite("Lax")
                .path("/")
                .maxAge(maxAgeSeconds)
                .build();
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class TokenClaims {
        private String email;
        private String name;
        private String picture;
        private boolean devAnon;
        private long iat;
        private long exp;
    }
}
