package com.octavianmironescu.tasklane.realtime;

import com.octavianmironescu.tasklane.activity.BoardActivity;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Pushes board changes to subscribers only after the database transaction has committed, so
 * clients never see a change that was rolled back.
 */
@Component
public class BoardEventBroadcaster {

    private final SimpMessagingTemplate messaging;

    public BoardEventBroadcaster(SimpMessagingTemplate messaging) {
        this.messaging = messaging;
    }

    @TransactionalEventListener
    void onBoardActivity(BoardActivity event) {
        messaging.convertAndSend("/topic/boards/" + event.activity().boardId(), event.activity());
    }
}
