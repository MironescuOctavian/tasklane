package com.octavianmironescu.tasklane.activity;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/** An activity entry, as returned by the REST API and pushed to WebSocket subscribers. */
public record ActivityResponse(UUID id, UUID boardId, ActivityType type, UUID actorId, String actorName,
                               Map<String, Object> payload, Instant createdAt) {
}
