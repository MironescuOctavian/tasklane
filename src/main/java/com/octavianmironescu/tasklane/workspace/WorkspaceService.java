package com.octavianmironescu.tasklane.workspace;

import com.octavianmironescu.tasklane.common.ConflictException;
import com.octavianmironescu.tasklane.common.ForbiddenException;
import com.octavianmironescu.tasklane.common.NotFoundException;
import com.octavianmironescu.tasklane.user.User;
import com.octavianmironescu.tasklane.user.UserRepository;
import com.octavianmironescu.tasklane.workspace.WorkspaceDtos.AddMemberRequest;
import com.octavianmironescu.tasklane.workspace.WorkspaceDtos.MemberResponse;
import com.octavianmironescu.tasklane.workspace.WorkspaceDtos.WorkspaceResponse;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WorkspaceService {

    private final WorkspaceRepository workspaces;
    private final WorkspaceMemberRepository members;
    private final UserRepository users;
    private final AccessGuard guard;

    public WorkspaceService(WorkspaceRepository workspaces, WorkspaceMemberRepository members,
                            UserRepository users, AccessGuard guard) {
        this.workspaces = workspaces;
        this.members = members;
        this.users = users;
        this.guard = guard;
    }

    @Transactional
    public WorkspaceResponse create(UUID userId, String name) {
        Workspace workspace = workspaces.save(new Workspace(name));
        members.save(new WorkspaceMember(workspace.getId(), userId, WorkspaceRole.OWNER));
        return toResponse(workspace, WorkspaceRole.OWNER);
    }

    @Transactional(readOnly = true)
    public List<WorkspaceResponse> listForUser(UUID userId) {
        Map<UUID, WorkspaceRole> roles = members.findByUserId(userId).stream()
                .collect(Collectors.toMap(WorkspaceMember::getWorkspaceId, WorkspaceMember::getRole));
        return workspaces.findAllForMember(userId).stream()
                .map(w -> toResponse(w, roles.get(w.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public WorkspaceResponse get(UUID workspaceId, UUID userId) {
        WorkspaceRole role = guard.requireWorkspaceRole(workspaceId, userId, WorkspaceRole.VIEWER);
        Workspace workspace = workspaces.findById(workspaceId)
                .orElseThrow(() -> new NotFoundException("Workspace not found"));
        return toResponse(workspace, role);
    }

    @Transactional
    public MemberResponse addMember(UUID workspaceId, UUID actorId, AddMemberRequest request) {
        WorkspaceRole actorRole = guard.requireWorkspaceRole(workspaceId, actorId, WorkspaceRole.ADMIN);
        if (request.role() == WorkspaceRole.OWNER && actorRole != WorkspaceRole.OWNER) {
            throw new ForbiddenException("Only an owner can add another owner");
        }
        User user = users.findByEmail(User.normalizeEmail(request.email()))
                .orElseThrow(() -> new NotFoundException("No user with that email. Ask them to sign up first."));
        if (members.findByWorkspaceIdAndUserId(workspaceId, user.getId()).isPresent()) {
            throw new ConflictException("That user is already a member");
        }
        WorkspaceMember member = members.save(new WorkspaceMember(workspaceId, user.getId(), request.role()));
        return toResponse(member, user);
    }

    @Transactional(readOnly = true)
    public List<MemberResponse> listMembers(UUID workspaceId, UUID userId) {
        guard.requireWorkspaceRole(workspaceId, userId, WorkspaceRole.VIEWER);
        List<WorkspaceMember> list = members.findByWorkspaceIdOrderByJoinedAt(workspaceId);
        Map<UUID, User> byId = users.findAllById(list.stream().map(WorkspaceMember::getUserId).toList())
                .stream().collect(Collectors.toMap(User::getId, Function.identity()));
        return list.stream().map(m -> toResponse(m, byId.get(m.getUserId()))).toList();
    }

    private static WorkspaceResponse toResponse(Workspace workspace, WorkspaceRole role) {
        return new WorkspaceResponse(workspace.getId(), workspace.getName(), role, workspace.getCreatedAt());
    }

    private static MemberResponse toResponse(WorkspaceMember member, User user) {
        return new MemberResponse(user.getId(), user.getEmail(), user.getDisplayName(), member.getRole(),
                member.getJoinedAt());
    }
}
