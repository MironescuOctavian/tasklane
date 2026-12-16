package com.octavianmironescu.tasklane.card;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public final class CardDtos {

    private CardDtos() {
    }

    public record CreateCardRequest(
            @NotNull UUID columnId,
            @NotBlank @Size(max = 200) String title,
            @Size(max = 10_000) String description) {
    }

    /** Replaces the editable fields. {@code version} is the one the client last saw. */
    public record UpdateCardRequest(
            @NotBlank @Size(max = 200) String title,
            @Size(max = 10_000) String description,
            UUID assigneeId,
            @NotNull Long version) {
    }

    /** Move to {@code columnId}, at {@code index} counted among the cards already there (0 = top). */
    public record MoveCardRequest(@NotNull UUID columnId, @Min(0) int index, @NotNull Long version) {
    }

    public record CardResponse(UUID id, UUID boardId, UUID columnId, String title, String description,
                               long position, UUID assigneeId, long version, Instant createdAt,
                               Instant updatedAt) {

        public static CardResponse from(Card card) {
            return new CardResponse(card.getId(), card.getBoardId(), card.getColumnId(), card.getTitle(),
                    card.getDescription(), card.getPosition(), card.getAssigneeId(), card.getVersion(),
                    card.getCreatedAt(), card.getUpdatedAt());
        }
    }
}
