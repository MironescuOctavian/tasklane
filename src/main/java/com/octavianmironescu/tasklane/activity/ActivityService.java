package com.octavianmironescu.tasklane.activity;

import com.octavianmironescu.tasklane.user.User;
import com.octavianmironescu.tasklane.user.UserRepository;
import com.octavianmironescu.tasklane.workspace.AccessGuard;
import com.octavianmironescu.tasklane.workspace.WorkspaceRole;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

@Service
public class ActivityService {

    private static final TypeReference<Map<String, Object>> MAP = new TypeReference<>() {
    };

    private final ActivityEventRepository events;
    private final UserRepository users;
    private final AccessGuard guard;
    private final ApplicationEventPublisher publisher;
    private final JsonMapper json;

    public ActivityService(ActivityEventRepository events, UserRepository users, AccessGuard guard,
                           ApplicationEventPublisher publisher, JsonMapper json) {
        this.events = events;
        this.users = users;
        this.guard = guard;
        this.publisher = publisher;
        this.json = json;
    }

    /**
     * Saves an audit entry in the caller's transaction and queues a live update. If the
     * transaction rolls back, neither the entry nor the update is sent.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(UUID boardId, UUID actorId, ActivityType type, Map<String, Object> payload) {
        ActivityEvent event = events.save(new ActivityEvent(boardId, actorId, type, json.writeValueAsString(payload)));
        String actorName = users.findById(actorId).map(User::getDisplayName).orElse(null);
        publisher.publishEvent(new BoardActivity(toResponse(event, actorName)));
    }

    @Transactional(readOnly = true)
    public List<ActivityResponse> recent(UUID boardId, UUID userId, int limit) {
        guard.requireBoardRole(boardId, userId, WorkspaceRole.VIEWER);
        List<ActivityEvent> list = events.findByBoardIdOrderByCreatedAtDesc(boardId, Limit.of(limit));
        Set<UUID> actorIds = list.stream().map(ActivityEvent::getActorId).collect(Collectors.toSet());
        Map<UUID, String> names = users.findAllById(actorIds).stream()
                .collect(Collectors.toMap(User::getId, User::getDisplayName));
        return list.stream().map(e -> toResponse(e, names.get(e.getActorId()))).toList();
    }

    private ActivityResponse toResponse(ActivityEvent event, String actorName) {
        return new ActivityResponse(event.getId(), event.getBoardId(), event.getType(), event.getActorId(),
                actorName, json.readValue(event.getPayload(), MAP), event.getCreatedAt());
    }
}
