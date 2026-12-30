package com.intern.team_activity_portal.Security;

import com.intern.team_activity_portal.Entity.User;
import com.intern.team_activity_portal.Enum.Role;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    @Test
    void generatedKey_isReusedAfterRestart(@TempDir Path dir) {
        User user = new User();
        user.setEmail("dev@portal.com");
        user.setRole(Role.DEVELOPER);
        CustomUserDetails details = new CustomUserDetails(user);
        Path file = dir.resolve("key");

        String token = new JwtService("", file).generateToken(details);

        assertTrue(new JwtService("", file).isTokenValid(token, details));
    }
}
