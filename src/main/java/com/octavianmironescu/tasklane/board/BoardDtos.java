package com.octavianmironescu.tasklane.board;

import com.octavianmironescu.tasklane.card.CardDtos.CardResponse;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class BoardDtos {

    private BoardDtos() {
    }

    public record CreateBoardRequest(@NotBlank @Size(max = 100) String name) {
    }

    public record CreateColumnRequest(@NotBlank @Size(max = 100) String name) {
    }

    public record BoardSummary(UUID id, UUID workspaceId, String name, Instant createdAt) {

        static BoardSummary from(Board board) {
            return new BoardSummary(board.getId(), board.getWorkspaceId(), board.getName(), board.getCreatedAt());
        }
    }

    public record ColumnResponse(UUID id, String name, long position, List<CardResponse> cards) {
    }

    /** Everything a client needs to draw a board, in one request. */
    public record BoardResponse(UUID id, UUID workspaceId, String name, List<ColumnResponse> columns) {
    }
}
