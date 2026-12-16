package com.octavianmironescu.tasklane.workspace;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public final class WorkspaceDtos {

    private WorkspaceDtos() {
    }

    public record CreateWorkspaceRequest(@NotBlank @Size(max = 100) String name) {
    }

    public record WorkspaceResponse(UUID id, String name, WorkspaceRole myRole, Instant createdAt) {
    }

    public record AddMemberRequest(@NotBlank @Email String email, @NotNull WorkspaceRole role) {
    }

    public record MemberResponse(UUID userId, String email, String displayName, WorkspaceRole role,
                                 Instant joinedAt) {
    }
}
