package com.octavianmironescu.tasklane.board;

import com.octavianmironescu.tasklane.auth.CurrentUser;
import com.octavianmironescu.tasklane.board.BoardDtos.BoardResponse;
import com.octavianmironescu.tasklane.board.BoardDtos.BoardSummary;
import com.octavianmironescu.tasklane.board.BoardDtos.ColumnResponse;
import com.octavianmironescu.tasklane.board.BoardDtos.CreateBoardRequest;
import com.octavianmironescu.tasklane.board.BoardDtos.CreateColumnRequest;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BoardController {

    private final BoardService service;

    public BoardController(BoardService service) {
        this.service = service;
    }

    @PostMapping("/api/workspaces/{workspaceId}/boards")
    @ResponseStatus(HttpStatus.CREATED)
    BoardResponse create(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID workspaceId,
                         @Valid @RequestBody CreateBoardRequest request) {
        return service.create(workspaceId, CurrentUser.id(jwt), request.name());
    }

    @GetMapping("/api/workspaces/{workspaceId}/boards")
    List<BoardSummary> list(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID workspaceId) {
        return service.list(workspaceId, CurrentUser.id(jwt));
    }

    @GetMapping("/api/boards/{boardId}")
    BoardResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID boardId) {
        return service.get(boardId, CurrentUser.id(jwt));
    }

    @PostMapping("/api/boards/{boardId}/columns")
    @ResponseStatus(HttpStatus.CREATED)
    ColumnResponse addColumn(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID boardId,
                             @Valid @RequestBody CreateColumnRequest request) {
        return service.addColumn(boardId, CurrentUser.id(jwt), request.name());
    }
}
