package com.songlistcreator.appengine.security;

import com.songlistcreator.core.application.user.EmailNormalizer;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Data
@Component
@ConfigurationProperties(prefix = "app.auth")
public class AuthProperties {

    private String googleClientId = "";
    private String jwtSecret = "";
    private String adminEmails = "";
    private boolean cookieSecure = true;
    private int cookieMaxAgeDays = 30;
    private boolean devMode = false;

    public List<String> getAdminEmailList() {
        List<String> result = new ArrayList<>();
        if (adminEmails == null || adminEmails.isBlank()) {
            return result;
        }
        for (String part : adminEmails.split(",")) {
            String normalized = EmailNormalizer.normalize(part);
            if (normalized != null) {
                result.add(normalized);
            }
        }
        return result;
    }
}
