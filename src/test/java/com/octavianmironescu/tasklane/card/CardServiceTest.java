package com.octavianmironescu.tasklane.card;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.octavianmironescu.tasklane.activity.ActivityService;
import com.octavianmironescu.tasklane.board.Board;
import com.octavianmironescu.tasklane.board.BoardColumnRepository;
import com.octavianmironescu.tasklane.board.BoardRepository;
import com.octavianmironescu.tasklane.card.CardDtos.MoveCardRequest;
import com.octavianmironescu.tasklane.card.CardDtos.UpdateCardRequest;
import com.octavianmironescu.tasklane.common.NotFoundException;
import com.octavianmironescu.tasklane.workspace.AccessGuard;
import com.octavianmironescu.tasklane.workspace.WorkspaceMemberRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;

class CardServiceTest {

    private final CardRepository cards = mock();
    private final BoardRepository boards = mock();
    private final WorkspaceMemberRepository members = mock();
    private final CardService service = new CardService(cards, boards, mock(BoardColumnRepository.class), members,
            new AccessGuard(members, boards), mock(ActivityService.class));

    @Test
    void outsidersGetTheSameAnswerForAnExistingCardAsForAMissingOne() {
        UUID outsider = UUID.randomUUID();
        UUID boardId = UUID.randomUUID();
        UUID columnId = UUID.randomUUID();
        UUID existing = UUID.randomUUID();
        UUID missing = UUID.randomUUID();
        when(cards.findById(existing)).thenReturn(Optional.of(new Card(boardId, columnId, "Secret", null, 1)));
        when(boards.findById(boardId)).thenReturn(Optional.of(new Board(UUID.randomUUID(), "Private board")));

        List<Consumer<UUID>> actions = List.of(
                id -> service.update(id, outsider, new UpdateCardRequest("Mine now", null, null, 0L)),
                id -> service.move(id, outsider, new MoveCardRequest(columnId, 0, 0L)),
                id -> service.delete(id, outsider));

        for (Consumer<UUID> action : actions) {
            assertThat(notFoundMessage(action, existing))
                    .isEqualTo(notFoundMessage(action, missing))
                    .isEqualTo("Card not found");
        }
    }

    private static String notFoundMessage(Consumer<UUID> action, UUID cardId) {
        return catchThrowableOfType(NotFoundException.class, () -> action.accept(cardId)).getMessage();
    }
}
