package com.octavianmironescu.tasklane.realtime;

import static java.util.concurrent.TimeUnit.MILLISECONDS;
import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.POST;

import com.octavianmironescu.tasklane.IntegrationTest;
import com.octavianmironescu.tasklane.activity.ActivityResponse;
import com.octavianmironescu.tasklane.activity.ActivityType;
import com.octavianmironescu.tasklane.auth.AuthDtos.AuthResponse;
import com.octavianmironescu.tasklane.board.BoardDtos.BoardResponse;
import com.octavianmironescu.tasklane.board.BoardDtos.CreateBoardRequest;
import com.octavianmironescu.tasklane.card.CardDtos.CardResponse;
import com.octavianmironescu.tasklane.card.CardDtos.CreateCardRequest;
import com.octavianmironescu.tasklane.workspace.WorkspaceDtos.CreateWorkspaceRequest;
import com.octavianmironescu.tasklane.workspace.WorkspaceDtos.WorkspaceResponse;
import java.lang.reflect.Type;
import java.net.URI;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.converter.JacksonJsonMessageConverter;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

class RealtimeIntegrationTest extends IntegrationTest {

    @LocalServerPort
    int port;

    @Test
    void membersReceiveBoardChangesLive() throws Exception {
        AuthResponse alice = register("Alice");
        BoardResponse board = createBoard(alice);
        StompSession session = connect(alice);
        BlockingQueue<ActivityResponse> received = subscribe(session, board);

        // The SUBSCRIBE frame is processed asynchronously, so keep making changes until one arrives.
        ActivityResponse event = null;
        for (int attempt = 0; attempt < 20 && event == null; attempt++) {
            createCard(alice, board, "Card " + attempt);
            event = received.poll(500, MILLISECONDS);
        }

        assertThat(event).isNotNull();
        assertThat(event.type()).isEqualTo(ActivityType.CARD_CREATED);
        assertThat(event.actorName()).isEqualTo("Alice");
        assertThat(event.boardId()).isEqualTo(board.id());
        session.disconnect();
    }

    @Test
    void outsidersCannotSubscribeToABoard() throws Exception {
        AuthResponse alice = register("Alice");
        AuthResponse mallory = register("Mallory");
        BoardResponse board = createBoard(alice);
        StompSession session = connect(mallory);
        BlockingQueue<ActivityResponse> received = subscribe(session, board);

        createCard(alice, board, "Secret plan");

        assertThat(received.poll(1, SECONDS)).isNull();
        // The server answers the forbidden SUBSCRIBE with an ERROR frame and closes the connection.
        for (int i = 0; i < 50 && session.isConnected(); i++) {
            Thread.sleep(100);
        }
        assertThat(session.isConnected()).isFalse();
    }

    private StompSession connect(AuthResponse as) throws Exception {
        WebSocketStompClient client = new WebSocketStompClient(new StandardWebSocketClient());
        client.setMessageConverter(new JacksonJsonMessageConverter());
        StompHeaders headers = new StompHeaders();
        headers.add("Authorization", "Bearer " + as.token());
        return client.connectAsync(URI.create("ws://localhost:" + port + "/ws"), new WebSocketHttpHeaders(),
                headers, new StompSessionHandlerAdapter() {
                }).get(10, SECONDS);
    }

    private static BlockingQueue<ActivityResponse> subscribe(StompSession session, BoardResponse board) {
        BlockingQueue<ActivityResponse> received = new LinkedBlockingQueue<>();
        session.subscribe("/topic/boards/" + board.id(), new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return ActivityResponse.class;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                received.add((ActivityResponse) payload);
            }
        });
        return received;
    }

    private BoardResponse createBoard(AuthResponse owner) {
        WorkspaceResponse workspace = call(owner, POST, "/api/workspaces", new CreateWorkspaceRequest("Live"),
                HttpStatus.CREATED, WorkspaceResponse.class);
        return call(owner, POST, "/api/workspaces/" + workspace.id() + "/boards", new CreateBoardRequest("Board"),
                HttpStatus.CREATED, BoardResponse.class);
    }

    private void createCard(AuthResponse as, BoardResponse board, String title) {
        call(as, POST, "/api/boards/" + board.id() + "/cards",
                new CreateCardRequest(board.columns().getFirst().id(), title, null), HttpStatus.CREATED,
                CardResponse.class);
    }
}
