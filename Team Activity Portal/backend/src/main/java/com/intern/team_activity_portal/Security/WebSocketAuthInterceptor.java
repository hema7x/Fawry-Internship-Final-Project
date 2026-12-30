package com.intern.team_activity_portal.Security;

import com.intern.team_activity_portal.Entity.User;
import com.intern.team_activity_portal.Repositories.UserRepository;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import org.springframework.lang.NonNull;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Requires a valid JWT to connect, and lets users subscribe only to their own notifications.
 */
@Component
@RequiredArgsConstructor
public class WebSocketAuthInterceptor implements ChannelInterceptor {

    private static final String USER_ID = "userId";

    private final JwtService jwtService;
    private final UserRepository userRepository;

    @Override
    public Message<?> preSend(@NonNull Message<?> message, @NonNull MessageChannel channel) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(message);
        StompCommand command = accessor.getCommand();
        if (command == null) {
            return message;
        }

        switch (command) {
            case CONNECT, STOMP -> sessionAttributes(accessor).put(USER_ID, authenticate(accessor));
            case SUBSCRIBE -> checkSubscription(accessor);
            // Notifications are only pushed by the server
            case SEND -> throw new AccessDeniedException("Clients cannot send messages");
            default -> {
            }
        }
        return message;
    }

    private Long authenticate(StompHeaderAccessor accessor) {
        String header = accessor.getFirstNativeHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            throw new AccessDeniedException("Missing token");
        }
        try {
            // Parsing also verifies the signature and expiry
            String email = jwtService.extractUsername(header.substring(7));
            return userRepository.findByEmail(email)
                    .filter(user -> Boolean.TRUE.equals(user.getState()))
                    .map(User::getId)
                    .orElseThrow(() -> new AccessDeniedException("Unknown or deactivated user"));
        } catch (JwtException | IllegalArgumentException e) {
            throw new AccessDeniedException("Invalid token");
        }
    }

    private void checkSubscription(StompHeaderAccessor accessor) {
        Object userId = sessionAttributes(accessor).get(USER_ID);
        String destination = accessor.getDestination();
        boolean allowed = userId != null
                && (("/topic/notifications-" + userId).equals(destination)
                || ("/queue/notifications-" + userId).equals(destination));
        if (!allowed) {
            throw new AccessDeniedException("Subscription not allowed");
        }
    }

    private Map<String, Object> sessionAttributes(StompHeaderAccessor accessor) {
        Map<String, Object> attributes = accessor.getSessionAttributes();
        if (attributes == null) {
            throw new AccessDeniedException("No WebSocket session");
        }
        return attributes;
    }
}
