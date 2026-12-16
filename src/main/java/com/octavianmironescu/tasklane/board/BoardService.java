package com.octavianmironescu.tasklane.board;

import com.octavianmironescu.tasklane.activity.ActivityService;
import com.octavianmironescu.tasklane.activity.ActivityType;
import com.octavianmironescu.tasklane.board.BoardDtos.BoardResponse;
import com.octavianmironescu.tasklane.board.BoardDtos.BoardSummary;
import com.octavianmironescu.tasklane.board.BoardDtos.ColumnResponse;
import com.octavianmironescu.tasklane.card.Card;
import com.octavianmironescu.tasklane.card.CardDtos.CardResponse;
import com.octavianmironescu.tasklane.card.CardRepository;
import com.octavianmironescu.tasklane.common.NotFoundException;
import com.octavianmironescu.tasklane.workspace.AccessGuard;
import com.octavianmironescu.tasklane.workspace.WorkspaceRole;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BoardService {

    private static final List<String> DEFAULT_COLUMNS = List.of("To do", "In progress", "Done");

    private final BoardRepository boards;
    private final BoardColumnRepository columns;
    private final CardRepository cards;
    private final AccessGuard guard;
    private final ActivityService activity;

    public BoardService(BoardRepository boards, BoardColumnRepository columns, CardRepository cards,
                        AccessGuard guard, ActivityService activity) {
        this.boards = boards;
        this.columns = columns;
        this.cards = cards;
        this.guard = guard;
        this.activity = activity;
    }

    @Transactional
    public BoardResponse create(UUID workspaceId, UUID userId, String name) {
        guard.requireWorkspaceRole(workspaceId, userId, WorkspaceRole.ADMIN);
        Board board = boards.save(new Board(workspaceId, name));
        for (int i = 0; i < DEFAULT_COLUMNS.size(); i++) {
            columns.save(new BoardColumn(board.getId(), DEFAULT_COLUMNS.get(i), Ranking.evenlySpaced(i)));
        }
        activity.record(board.getId(), userId, ActivityType.BOARD_CREATED, Map.of("name", board.getName()));
        return load(board);
    }

    @Transactional(readOnly = true)
    public List<BoardSummary> list(UUID workspaceId, UUID userId) {
        guard.requireWorkspaceRole(workspaceId, userId, WorkspaceRole.VIEWER);
        return boards.findByWorkspaceIdOrderByCreatedAt(workspaceId).stream().map(BoardSummary::from).toList();
    }

    @Transactional(readOnly = true)
    public BoardResponse get(UUID boardId, UUID userId) {
        return load(guard.requireBoardRole(boardId, userId, WorkspaceRole.VIEWER));
    }

    @Transactional
    public ColumnResponse addColumn(UUID boardId, UUID userId, String name) {
        guard.requireBoardRole(boardId, userId, WorkspaceRole.ADMIN);
        boards.lockById(boardId).orElseThrow(() -> new NotFoundException("Board not found"));
        List<BoardColumn> existing = columns.findByBoardIdOrderByPosition(boardId);
        Long last = existing.isEmpty() ? null : existing.getLast().getPosition();
        long position = Ranking.between(last, null).orElseThrow();
        BoardColumn column = columns.save(new BoardColumn(boardId, name, position));
        activity.record(boardId, userId, ActivityType.COLUMN_CREATED,
                Map.of("columnId", column.getId(), "name", column.getName()));
        return new ColumnResponse(column.getId(), column.getName(), column.getPosition(), List.of());
    }

    private BoardResponse load(Board board) {
        Map<UUID, List<CardResponse>> cardsByColumn = cards.findByBoardIdOrderByPosition(board.getId()).stream()
                .collect(Collectors.groupingBy(Card::getColumnId,
                        Collectors.mapping(CardResponse::from, Collectors.toList())));
        List<ColumnResponse> columnResponses = columns.findByBoardIdOrderByPosition(board.getId()).stream()
                .map(c -> new ColumnResponse(c.getId(), c.getName(), c.getPosition(),
                        cardsByColumn.getOrDefault(c.getId(), List.of())))
                .toList();
        return new BoardResponse(board.getId(), board.getWorkspaceId(), board.getName(), columnResponses);
    }
}
