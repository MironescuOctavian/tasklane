package com.octavianmironescu.tasklane.realtime;

import com.octavianmironescu.tasklane.auth.CurrentUser;
import com.octavianmironescu.tasklane.workspace.AccessGuard;
import com.octavianmironescu.tasklane.workspace.WorkspaceRole;
import java.security.Principal;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

/**
 * Authenticates STOMP connections and authorizes subscriptions.
 *
 * <p>Browsers can't set headers on the WebSocket handshake, so the client sends
 * {@code Authorization: Bearer <token>} in the STOMP CONNECT frame instead. Every SUBSCRIBE is then
 * checked against board membership, so nobody can listen to a board they are not allowed to see.
 */
@Component
public class StompAuthInterceptor implements ChannelInterceptor {

    private static final Pattern BOARD_TOPIC = Pattern.compile("^/topic/boards/([0-9a-fA-F-]{36})$");

    private final JwtDecoder jwtDecoder;
    private final AccessGuard guard;

    public StompAuthInterceptor(JwtDecoder jwtDecoder, AccessGuard guard) {
        this.jwtDecoder = jwtDecoder;
        this.guard = guard;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null || accessor.getCommand() == null) {
            return message;
        }
        if (accessor.getCommand() == StompCommand.CONNECT) {
            accessor.setUser(authenticate(accessor.getFirstNativeHeader("Authorization")));
        } else if (accessor.getCommand() == StompCommand.SUBSCRIBE) {
            authorizeSubscription(accessor.getUser(), accessor.getDestination());
        } else if (accessor.getCommand() == StompCommand.SEND) {
            // Clients only listen; all changes go through the REST API.
            throw new AccessDeniedException("Sending messages is not supported");
        }
        return message;
    }

    private JwtAuthenticationToken authenticate(String header) {
        if (header == null || !header.startsWith("Bearer ")) {
            throw new AccessDeniedException("Missing bearer token");
        }
        Jwt jwt = jwtDecoder.decode(header.substring("Bearer ".length()));
        return new JwtAuthenticationToken(jwt);
    }

    private void authorizeSubscription(Principal principal, String destination) {
        if (!(principal instanceof JwtAuthenticationToken token)) {
            throw new AccessDeniedException("Not authenticated");
        }
        Matcher matcher = destination == null ? null : BOARD_TOPIC.matcher(destination);
        if (matcher == null || !matcher.matches()) {
            throw new AccessDeniedException("Unknown destination");
        }
        UUID boardId = UUID.fromString(matcher.group(1));
        guard.requireBoardRole(boardId, CurrentUser.id(token.getToken()), WorkspaceRole.VIEWER);
    }
}
