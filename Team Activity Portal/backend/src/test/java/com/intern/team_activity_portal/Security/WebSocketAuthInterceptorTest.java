package com.intern.team_activity_portal.Security;

import com.intern.team_activity_portal.Entity.User;
import com.intern.team_activity_portal.Enum.Role;
import com.intern.team_activity_portal.Repositories.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.security.access.AccessDeniedException;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WebSocketAuthInterceptorTest {

    @TempDir
    private Path tempDir;

    private JwtService jwtService;
    private final Map<String, Object> session = new HashMap<>();

    @Mock
    private UserRepository userRepository;

    @Mock
    private MessageChannel channel;

    private WebSocketAuthInterceptor interceptor;
    private User user;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService("", tempDir.resolve("key"));
        interceptor = new WebSocketAuthInterceptor(jwtService, userRepository);
        user = new User();
        user.setId(8L);
        user.setEmail("dev@portal.com");
        user.setRole(Role.DEVELOPER);
        user.setState(true);
    }

    private void send(StompCommand command, String token, String destination) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(command);
        accessor.setSessionAttributes(session);
        if (token != null) {
            accessor.setNativeHeader("Authorization", "Bearer " + token);
        }
        if (destination != null) {
            accessor.setDestination(destination);
        }
        interceptor.preSend(MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders()), channel);
    }

    private void connect() {
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        send(StompCommand.CONNECT, jwtService.generateToken(new CustomUserDetails(user)), null);
    }

    @Test
    void connect_withoutOrWithInvalidToken_isRejected() {
        assertThrows(AccessDeniedException.class, () -> send(StompCommand.CONNECT, null, null));
        assertThrows(AccessDeniedException.class, () -> send(StompCommand.CONNECT, "not-a-token", null));
    }

    @Test
    void connect_withDeactivatedUser_isRejected() {
        user.setState(false);
        assertThrows(AccessDeniedException.class, this::connect);
    }

    @Test
    void subscribe_allowsOnlyOwnNotifications() {
        connect();
        assertDoesNotThrow(() -> send(StompCommand.SUBSCRIBE, null, "/topic/notifications-8"));
        assertThrows(AccessDeniedException.class, () -> send(StompCommand.SUBSCRIBE, null, "/topic/notifications-9"));
        assertThrows(AccessDeniedException.class, () -> send(StompCommand.SUBSCRIBE, null, "/topic/**"));
    }

    @Test
    void subscribe_beforeConnect_isRejected() {
        assertThrows(AccessDeniedException.class, () -> send(StompCommand.SUBSCRIBE, null, "/topic/notifications-8"));
    }

    @Test
    void send_isRejected() {
        connect();
        assertThrows(AccessDeniedException.class, () -> send(StompCommand.SEND, null, "/topic/notifications-9"));
    }
}
