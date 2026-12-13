package com.songlistcreator.appengine.security;

import com.songlistcreator.core.application.user.UserRoleResolver;
import com.songlistcreator.core.domain.user.UserRole;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private static final String DEFAULT_LOCAL_ADMIN_EMAIL = "admin@local.dev";

    private final JwtCookieService jwtCookieService;
    private final UserRoleResolver userRoleResolver;
    private final AuthProperties authProperties;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        try {
            String token = jwtCookieService.extractCookieToken(request);
            JwtCookieService.TokenClaims claims = jwtCookieService.parseAndVerify(token);

            if (claims != null) {
                if (!(claims.isDevAnon() && authProperties.isDevMode()) && claims.getEmail() != null) {
                    authenticateEmail(claims.getEmail(), claims.getName(), claims.getPicture());
                }
            } else if (authProperties.isDevMode()) {
                authenticateEmail(DEFAULT_LOCAL_ADMIN_EMAIL, "Local Admin", null);
            }

            filterChain.doFilter(request, response);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private void authenticateEmail(String email, String name, String picture) {
        UserRole role = userRoleResolver.resolveRole(email);
        if (role == UserRole.ANONYMOUS) {
            return;
        }
        AuthPrincipal principal = AuthPrincipal.builder()
                .email(email)
                .name(name != null && !name.isBlank() ? name : email)
                .picture(picture)
                .role(role)
                .build();
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                principal,
                null,
                List.of(new SimpleGrantedAuthority("ROLE_" + role.name())));
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }
}
