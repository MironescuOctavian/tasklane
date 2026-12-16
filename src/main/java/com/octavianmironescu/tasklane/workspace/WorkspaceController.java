package com.octavianmironescu.tasklane.workspace;

import com.octavianmironescu.tasklane.auth.CurrentUser;
import com.octavianmironescu.tasklane.workspace.WorkspaceDtos.AddMemberRequest;
import com.octavianmironescu.tasklane.workspace.WorkspaceDtos.CreateWorkspaceRequest;
import com.octavianmironescu.tasklane.workspace.WorkspaceDtos.MemberResponse;
import com.octavianmironescu.tasklane.workspace.WorkspaceDtos.WorkspaceResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/workspaces")
public class WorkspaceController {

    private final WorkspaceService service;

    public WorkspaceController(WorkspaceService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    WorkspaceResponse create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateWorkspaceRequest request) {
        return service.create(CurrentUser.id(jwt), request.name());
    }

    @GetMapping
    List<WorkspaceResponse> list(@AuthenticationPrincipal Jwt jwt) {
        return service.listForUser(CurrentUser.id(jwt));
    }

    @GetMapping("/{workspaceId}")
    WorkspaceResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID workspaceId) {
        return service.get(workspaceId, CurrentUser.id(jwt));
    }

    @GetMapping("/{workspaceId}/members")
    List<MemberResponse> members(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID workspaceId) {
        return service.listMembers(workspaceId, CurrentUser.id(jwt));
    }

    @PostMapping("/{workspaceId}/members")
    @ResponseStatus(HttpStatus.CREATED)
    MemberResponse addMember(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID workspaceId,
                             @Valid @RequestBody AddMemberRequest request) {
        return service.addMember(workspaceId, CurrentUser.id(jwt), request);
    }
}
