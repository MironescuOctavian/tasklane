package com.octavianmironescu.tasklane.auth;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Origins allowed to call the API and open WebSocket connections (e.g. the Vite dev server). */
@ConfigurationProperties("tasklane.cors")
public record CorsProperties(List<String> allowedOrigins) {
}
