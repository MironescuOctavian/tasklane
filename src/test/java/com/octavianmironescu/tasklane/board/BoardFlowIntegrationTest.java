package com.octavianmironescu.tasklane.board;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;

import com.octavianmironescu.tasklane.IntegrationTest;
import com.octavianmironescu.tasklane.activity.ActivityResponse;
import com.octavianmironescu.tasklane.activity.ActivityType;
import com.octavianmironescu.tasklane.auth.AuthDtos.AuthResponse;
import com.octavianmironescu.tasklane.auth.AuthDtos.LoginRequest;
import com.octavianmironescu.tasklane.auth.AuthDtos.RegisterRequest;
import com.octavianmironescu.tasklane.board.BoardDtos.BoardResponse;
import com.octavianmironescu.tasklane.board.BoardDtos.ColumnResponse;
import com.octavianmironescu.tasklane.board.BoardDtos.CreateBoardRequest;
import com.octavianmironescu.tasklane.card.CardDtos.CardResponse;
import com.octavianmironescu.tasklane.card.CardDtos.CreateCardRequest;
import com.octavianmironescu.tasklane.card.CardDtos.MoveCardRequest;
import com.octavianmironescu.tasklane.workspace.WorkspaceDtos.AddMemberRequest;
import com.octavianmironescu.tasklane.workspace.WorkspaceDtos.CreateWorkspaceRequest;
import com.octavianmironescu.tasklane.workspace.WorkspaceDtos.MemberResponse;
import com.octavianmironescu.tasklane.workspace.WorkspaceDtos.WorkspaceResponse;
import com.octavianmironescu.tasklane.workspace.WorkspaceRole;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;

class BoardFlowIntegrationTest extends IntegrationTest {

    @Test
    void teamWorksOnABoardWithRolesAndConflictDetection() {
        AuthResponse alice = register("Alice");
        AuthResponse bob = register("Bob");
        AuthResponse carol = register("Carol");

        WorkspaceResponse workspace = call(alice, POST, "/api/workspaces",
                new CreateWorkspaceRequest("Platform team"), HttpStatus.CREATED, WorkspaceResponse.class);
        BoardResponse board = call(alice, POST, "/api/workspaces/" + workspace.id() + "/boards",
                new CreateBoardRequest("Sprint 1"), HttpStatus.CREATED, BoardResponse.class);
        assertThat(board.columns()).extracting(ColumnResponse::name)
                .containsExactly("To do", "In progress", "Done");

        // Outsiders can't even tell the board exists.
        send(bob, GET, "/api/boards/" + board.id(), null).expectStatus().isNotFound();

        String membersUri = "/api/workspaces/" + workspace.id() + "/members";
        call(alice, POST, membersUri, new AddMemberRequest(bob.user().email(), WorkspaceRole.MEMBER),
                HttpStatus.CREATED, MemberResponse.class);
        call(alice, POST, membersUri, new AddMemberRequest(carol.user().email(), WorkspaceRole.VIEWER),
                HttpStatus.CREATED, MemberResponse.class);

        UUID todo = board.columns().get(0).id();
        UUID doing = board.columns().get(1).id();
        String cardsUri = "/api/boards/" + board.id() + "/cards";
        CardResponse card = call(bob, POST, cardsUri, new CreateCardRequest(todo, "Write tests", null),
                HttpStatus.CREATED, CardResponse.class);

        // An outsider gets the same answer for a real card as for one that doesn't exist.
        AuthResponse dave = register("Dave");
        for (UUID cardId : List.of(card.id(), UUID.randomUUID())) {
            ProblemDetail problem = call(dave, DELETE, "/api/cards/" + cardId, null,
                    HttpStatus.NOT_FOUND, ProblemDetail.class);
            assertThat(problem.getDetail()).isEqualTo("Card not found");
        }

        // Viewers can read but not change anything.
        send(carol, POST, cardsUri, new CreateCardRequest(todo, "Sneaky", null)).expectStatus().isForbidden();

        // A move based on an old version is rejected instead of overwriting someone else's change.
        String moveUri = "/api/cards/" + card.id() + "/move";
        send(bob, POST, moveUri, new MoveCardRequest(doing, 0, card.version() + 1))
                .expectStatus().isEqualTo(HttpStatus.CONFLICT);

        CardResponse moved = call(bob, POST, moveUri, new MoveCardRequest(doing, 0, card.version()),
                HttpStatus.OK, CardResponse.class);
        assertThat(moved.columnId()).isEqualTo(doing);
        assertThat(moved.version()).isGreaterThan(card.version());

        BoardResponse reloaded = get(carol, "/api/boards/" + board.id(), BoardResponse.class);
        assertThat(reloaded.columns().get(1).cards()).extracting(CardResponse::title).containsExactly("Write tests");

        ActivityResponse[] activity = get(carol, "/api/boards/" + board.id() + "/activity", ActivityResponse[].class);
        assertThat(activity).extracting(ActivityResponse::type)
                .containsExactly(ActivityType.CARD_MOVED, ActivityType.CARD_CREATED, ActivityType.BOARD_CREATED);
        assertThat(activity[0].actorName()).isEqualTo("Bob");
    }

    @Test
    void cardsKeepTheirOrderThroughManyMovesIntoTheSameSlot() {
        AuthResponse alice = register("Alice");
        WorkspaceResponse workspace = call(alice, POST, "/api/workspaces",
                new CreateWorkspaceRequest("Ordering"), HttpStatus.CREATED, WorkspaceResponse.class);
        BoardResponse board = call(alice, POST, "/api/workspaces/" + workspace.id() + "/boards",
                new CreateBoardRequest("Board"), HttpStatus.CREATED, BoardResponse.class);
        UUID todo = board.columns().getFirst().id();
        for (String title : List.of("A", "B", "C")) {
            call(alice, POST, "/api/boards/" + board.id() + "/cards", new CreateCardRequest(todo, title, null),
                    HttpStatus.CREATED, CardResponse.class);
        }

        // Moving the last card to index 1 swaps the last two cards and halves the gap between the
        // first two each time. 20 rounds is more than enough to force at least one renumbering.
        for (int round = 0; round < 20; round++) {
            List<CardResponse> before = cardsIn(alice, board.id());
            CardResponse last = before.getLast();
            call(alice, POST, "/api/cards/" + last.id() + "/move", new MoveCardRequest(todo, 1, last.version()),
                    HttpStatus.OK, CardResponse.class);

            List<String> expected = List.of(before.get(0).title(), before.get(2).title(), before.get(1).title());
            assertThat(cardsIn(alice, board.id())).extracting(CardResponse::title).isEqualTo(expected);
        }
    }

    @Test
    void authErrorsUseTheRightStatusCodes() {
        AuthResponse alice = register("Alice");

        http.get().uri("/api/workspaces").exchange().expectStatus().isUnauthorized();

        http.post().uri("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .body(new RegisterRequest(alice.user().email(), "Alice again", "another-password"))
                .exchange().expectStatus().isEqualTo(HttpStatus.CONFLICT);

        http.post().uri("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .body(new RegisterRequest("not-an-email", "X", "short"))
                .exchange().expectStatus().isBadRequest();

        // 37 characters but 74 bytes, over BCrypt's limit of 72 bytes.
        http.post().uri("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .body(new RegisterRequest("long-password@example.com", "X", "ș".repeat(37)))
                .exchange().expectStatus().isBadRequest();

        http.post().uri("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .body(new LoginRequest(alice.user().email(), "wrong-password"))
                .exchange().expectStatus().isUnauthorized();

        http.post().uri("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .body(new LoginRequest(alice.user().email(), "correct-horse-battery"))
                .exchange().expectStatus().isOk();
    }

    private List<CardResponse> cardsIn(AuthResponse as, UUID boardId) {
        return get(as, "/api/boards/" + boardId, BoardResponse.class).columns().getFirst().cards();
    }
}
