package com.octavianmironescu.tasklane.auth;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param secret HMAC key for signing tokens, at least 32 bytes. Set JWT_SECRET outside development.
 * @param ttl    how long an access token stays valid
 * @param issuer value of the "iss" claim, checked on every request
 */
@ConfigurationProperties("tasklane.jwt")
public record JwtProperties(String secret, Duration ttl, String issuer) {

    public JwtProperties {
        if (secret == null || secret.length() < 32) {
            throw new IllegalArgumentException("tasklane.jwt.secret must be at least 32 characters");
        }
    }
}
