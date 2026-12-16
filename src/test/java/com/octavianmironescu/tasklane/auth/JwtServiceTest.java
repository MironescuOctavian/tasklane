package com.octavianmironescu.tasklane.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.octavianmironescu.tasklane.user.User;
import java.time.Duration;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.test.util.ReflectionTestUtils;

class JwtServiceTest {

    private final SecurityConfig config = new SecurityConfig();

    @Test
    void issuedTokenRoundTripsWithUserIdAsSubject() {
        JwtProperties properties = properties("a-test-secret-that-is-long-enough-123456");
        SecretKey key = config.jwtSigningKey(properties);
        JwtService service = new JwtService(config.jwtEncoder(key), properties);
        User user = user("Alice");

        Jwt jwt = config.jwtDecoder(key, properties).decode(service.issue(user));

        assertThat(jwt.getSubject()).isEqualTo(user.getId().toString());
        assertThat(jwt.getClaimAsString("name")).isEqualTo("Alice");
        assertThat(jwt.getClaimAsString("iss")).isEqualTo("tasklane");
    }

    @Test
    void tokenSignedWithAnotherKeyIsRejected() {
        JwtProperties ours = properties("a-test-secret-that-is-long-enough-123456");
        JwtProperties theirs = properties("a-different-secret-that-is-long-enough-9");
        String forged = new JwtService(config.jwtEncoder(config.jwtSigningKey(theirs)), theirs).issue(user("Mallory"));
        JwtDecoder decoder = config.jwtDecoder(config.jwtSigningKey(ours), ours);

        assertThatThrownBy(() -> decoder.decode(forged)).isInstanceOf(JwtException.class);
    }

    @Test
    void shortSecretIsRefusedAtStartup() {
        assertThatThrownBy(() -> properties("too-short"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private static JwtProperties properties(String secret) {
        return new JwtProperties(secret, Duration.ofHours(1), "tasklane");
    }

    private static User user(String name) {
        User user = new User(name.toLowerCase() + "@example.com", name, "{noop}irrelevant");
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        return user;
    }
}
