package com.octavianmironescu.tasklane.activity;

import com.octavianmironescu.tasklane.auth.CurrentUser;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
public class ActivityController {

    private final ActivityService service;

    public ActivityController(ActivityService service) {
        this.service = service;
    }

    @GetMapping("/api/boards/{boardId}/activity")
    List<ActivityResponse> recent(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID boardId,
                                  @RequestParam(defaultValue = "50") @Min(1) @Max(200) int limit) {
        return service.recent(boardId, CurrentUser.id(jwt), limit);
    }
}
