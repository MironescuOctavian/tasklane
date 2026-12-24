package com.octavianmironescu.tasklane.card;

import com.octavianmironescu.tasklane.activity.ActivityService;
import com.octavianmironescu.tasklane.activity.ActivityType;
import com.octavianmironescu.tasklane.board.Board;
import com.octavianmironescu.tasklane.board.BoardColumn;
import com.octavianmironescu.tasklane.board.BoardColumnRepository;
import com.octavianmironescu.tasklane.board.BoardRepository;
import com.octavianmironescu.tasklane.board.Ranking;
import com.octavianmironescu.tasklane.card.CardDtos.CardResponse;
import com.octavianmironescu.tasklane.card.CardDtos.CreateCardRequest;
import com.octavianmironescu.tasklane.card.CardDtos.MoveCardRequest;
import com.octavianmironescu.tasklane.card.CardDtos.UpdateCardRequest;
import com.octavianmironescu.tasklane.common.ConflictException;
import com.octavianmironescu.tasklane.common.NotFoundException;
import com.octavianmironescu.tasklane.workspace.AccessGuard;
import com.octavianmironescu.tasklane.workspace.WorkspaceMemberRepository;
import com.octavianmironescu.tasklane.workspace.WorkspaceRole;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalLong;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CardService {

    private final CardRepository cards;
    private final BoardRepository boards;
    private final BoardColumnRepository columns;
    private final WorkspaceMemberRepository members;
    private final AccessGuard guard;
    private final ActivityService activity;

    public CardService(CardRepository cards, BoardRepository boards, BoardColumnRepository columns,
                       WorkspaceMemberRepository members, AccessGuard guard, ActivityService activity) {
        this.cards = cards;
        this.boards = boards;
        this.columns = columns;
        this.members = members;
        this.guard = guard;
        this.activity = activity;
    }

    @Transactional
    public CardResponse create(UUID boardId, UUID userId, CreateCardRequest request) {
        guard.requireBoardRole(boardId, userId, WorkspaceRole.MEMBER);
        lockBoard(boardId);
        BoardColumn column = requireColumn(boardId, request.columnId());
        List<Card> inColumn = cards.findByColumnIdOrderByPosition(column.getId());
        Long last = inColumn.isEmpty() ? null : inColumn.getLast().getPosition();
        long position = Ranking.between(last, null).orElseThrow();

        Card card = cards.saveAndFlush(new Card(boardId, column.getId(), request.title(), request.description(), position));
        CardResponse response = CardResponse.from(card);
        activity.record(boardId, userId, ActivityType.CARD_CREATED, Map.of("card", response));
        return response;
    }

    @Transactional
    public CardResponse update(UUID cardId, UUID userId, UpdateCardRequest request) {
        Card card = requireCard(cardId);
        Board board = requireCardEditor(card, userId);
        checkVersion(card, request.version());
        if (request.assigneeId() != null
                && members.findByWorkspaceIdAndUserId(board.getWorkspaceId(), request.assigneeId()).isEmpty()) {
            throw new NotFoundException("The assignee is not a member of this workspace");
        }

        card.edit(request.title(), request.description(), request.assigneeId());
        CardResponse response = CardResponse.from(cards.saveAndFlush(card));
        activity.record(board.getId(), userId, ActivityType.CARD_UPDATED, Map.of("card", response));
        return response;
    }

    @Transactional
    public CardResponse move(UUID cardId, UUID userId, MoveCardRequest request) {
        Card card = requireCard(cardId);
        requireCardEditor(card, userId);
        lockBoard(card.getBoardId());
        checkVersion(card, request.version());
        BoardColumn target = requireColumn(card.getBoardId(), request.columnId());
        UUID fromColumnId = card.getColumnId();

        List<Card> siblings = cards.findByColumnIdOrderByPosition(target.getId()).stream()
                .filter(c -> !c.getId().equals(card.getId()))
                .toList();
        int index = Math.min(request.index(), siblings.size());
        Long before = index > 0 ? siblings.get(index - 1).getPosition() : null;
        Long after = index < siblings.size() ? siblings.get(index).getPosition() : null;

        OptionalLong position = Ranking.between(before, after);
        if (position.isPresent()) {
            card.moveTo(target.getId(), position.getAsLong());
        } else {
            // No gap left between the neighbours: renumber the whole column once.
            List<Card> ordered = new ArrayList<>(siblings);
            ordered.add(index, card);
            for (int i = 0; i < ordered.size(); i++) {
                ordered.get(i).moveTo(target.getId(), Ranking.evenlySpaced(i));
            }
        }

        CardResponse response = CardResponse.from(cards.saveAndFlush(card));
        activity.record(card.getBoardId(), userId, ActivityType.CARD_MOVED,
                Map.of("card", response, "fromColumnId", fromColumnId, "index", index));
        return response;
    }

    @Transactional
    public void delete(UUID cardId, UUID userId) {
        Card card = requireCard(cardId);
        requireCardEditor(card, userId);
        lockBoard(card.getBoardId());
        cards.delete(card);
        activity.record(card.getBoardId(), userId, ActivityType.CARD_DELETED,
                Map.of("cardId", card.getId(), "columnId", card.getColumnId(), "title", card.getTitle()));
    }

    private Card requireCard(UUID cardId) {
        return cards.findById(cardId).orElseThrow(() -> new NotFoundException("Card not found"));
    }

    /** Outsiders get the same answer as for a card that doesn't exist, so card ids can't be probed. */
    private Board requireCardEditor(Card card, UUID userId) {
        try {
            return guard.requireBoardRole(card.getBoardId(), userId, WorkspaceRole.MEMBER);
        } catch (NotFoundException e) {
            throw new NotFoundException("Card not found");
        }
    }

    private void lockBoard(UUID boardId) {
        boards.lockById(boardId).orElseThrow(() -> new NotFoundException("Board not found"));
    }

    private BoardColumn requireColumn(UUID boardId, UUID columnId) {
        return columns.findById(columnId)
                .filter(c -> c.getBoardId().equals(boardId))
                .orElseThrow(() -> new NotFoundException("Column not found on this board"));
    }

    private static void checkVersion(Card card, Long expected) {
        if (!Objects.equals(card.getVersion(), expected)) {
            throw new ConflictException("This card was changed by someone else. Reload and try again.");
        }
    }
}
