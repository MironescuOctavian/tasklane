package com.octavianmironescu.tasklane;

import com.octavianmironescu.tasklane.auth.AuthDtos.AuthResponse;
import com.octavianmironescu.tasklane.auth.AuthDtos.RegisterRequest;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Base class for tests that run the whole app against PostgreSQL in Docker. Skipped (not failed)
 * on machines without Docker; CI always has it.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@Import(TestcontainersConfiguration.class)
@Testcontainers(disabledWithoutDocker = true)
public abstract class IntegrationTest {

    @Autowired
    protected RestTestClient http;

    protected AuthResponse register(String name) {
        String email = name.toLowerCase() + "-" + UUID.randomUUID() + "@example.com";
        return http.post().uri("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new RegisterRequest(email, name, "correct-horse-battery"))
                .exchange()
                .expectStatus().isCreated()
                .expectBody(AuthResponse.class).returnResult().getResponseBody();
    }

    protected RestTestClient.ResponseSpec send(AuthResponse as, HttpMethod method, String uri, Object body) {
        RestTestClient.RequestBodySpec request = http.method(method).uri(uri)
                .headers(h -> h.setBearerAuth(as.token()));
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).body(body);
        }
        return request.exchange();
    }

    protected <T> T call(AuthResponse as, HttpMethod method, String uri, Object body, HttpStatus expected,
                         Class<T> type) {
        return send(as, method, uri, body)
                .expectStatus().isEqualTo(expected)
                .expectBody(type).returnResult().getResponseBody();
    }

    protected <T> T get(AuthResponse as, String uri, Class<T> type) {
        return call(as, HttpMethod.GET, uri, null, HttpStatus.OK, type);
    }
}
