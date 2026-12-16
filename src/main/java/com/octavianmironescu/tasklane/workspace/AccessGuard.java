package com.octavianmironescu.tasklane.workspace;

import com.octavianmironescu.tasklane.board.Board;
import com.octavianmironescu.tasklane.board.BoardRepository;
import com.octavianmironescu.tasklane.common.ForbiddenException;
import com.octavianmironescu.tasklane.common.NotFoundException;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * The single place that answers "may this user do this here?".
 *
 * <p>Non-members get 404 rather than 403, so ids of other teams' workspaces and boards can't be
 * probed. Members whose role is too low get 403.
 */
@Component
public class AccessGuard {

    private final WorkspaceMemberRepository members;
    private final BoardRepository boards;

    public AccessGuard(WorkspaceMemberRepository members, BoardRepository boards) {
        this.members = members;
        this.boards = boards;
    }

    public WorkspaceRole requireWorkspaceRole(UUID workspaceId, UUID userId, WorkspaceRole required) {
        WorkspaceRole role = members.findByWorkspaceIdAndUserId(workspaceId, userId)
                .map(WorkspaceMember::getRole)
                .orElseThrow(() -> new NotFoundException("Workspace not found"));
        if (!role.atLeast(required)) {
            throw new ForbiddenException("This action needs the " + required + " role or higher");
        }
        return role;
    }

    public Board requireBoardRole(UUID boardId, UUID userId, WorkspaceRole required) {
        Board board = boards.findById(boardId).orElseThrow(() -> new NotFoundException("Board not found"));
        try {
            requireWorkspaceRole(board.getWorkspaceId(), userId, required);
        } catch (NotFoundException e) {
            throw new NotFoundException("Board not found");
        }
        return board;
    }
}
