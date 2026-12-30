//package com.intern.team_activity_portal.controller;
//
//import com.intern.team_activity_portal.Entity.User;
//import com.intern.team_activity_portal.Enum.Role;
//import com.intern.team_activity_portal.Repositories.SquadRepository;
//import com.intern.team_activity_portal.Repositories.UserRepository;
//import com.intern.team_activity_portal.Security.CustomUserDetails;
//import com.intern.team_activity_portal.Security.JwtService;
//import org.junit.jupiter.api.DisplayName;
//import org.junit.jupiter.api.Test;
//import org.junit.jupiter.api.extension.ExtendWith;
//import org.mockito.InjectMocks;
//import org.mockito.Mock;
//import org.mockito.junit.jupiter.MockitoExtension;
//import org.springframework.http.HttpStatus;
//import org.springframework.http.ResponseEntity;
//import org.springframework.security.authentication.AuthenticationManager;
//import org.springframework.security.authentication.DisabledException;
//import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
//import org.springframework.security.crypto.password.PasswordEncoder;
//
//import java.util.List;
//import java.util.Map;
//import java.util.Optional;
//
//import static org.assertj.core.api.Assertions.assertThat;
//import static org.mockito.ArgumentMatchers.any;
//import static org.mockito.Mockito.verifyNoInteractions;
//import static org.mockito.Mockito.when;
//
//@ExtendWith(MockitoExtension.class)
//class AuthControllerLoginTest {
//
//    @Mock
//    private UserRepository userRepository;
//
//    @Mock
//    private SquadRepository squadRepository;
//
//    @Mock
//    private PasswordEncoder passwordEncoder;
//
//    @Mock
//    private AuthenticationManager authenticationManager;
//
//    @Mock
//    private JwtService jwtService;
//
//    @InjectMocks
//    private AuthController authController;
//
//    @Test
//    @DisplayName("Should return 403 FORBIDDEN when user account is deactivated (state == false)")
//    void login_whenUserIsDeactivated_shouldReturnForbidden() {
//        User deactivatedUser = new User();
//        deactivatedUser.setEmail("deactivated@portal.com");
//        deactivatedUser.setState(false);
//
//        when(userRepository.findByEmail("deactivated@portal.com")).thenReturn(Optional.of(deactivatedUser));
//
//        ResponseEntity<?> response = authController.login(Map.of(
//                "email", "deactivated@portal.com",
//                "password", "123456"
//        ));
//
//        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
//        @SuppressWarnings("unchecked")
//        Map<String, String> body = (Map<String, String>) response.getBody();
//        assertThat(body).containsEntry("message", "Your account has been deactivated. Please contact your administrator.");
//        verifyNoInteractions(authenticationManager);
//    }
//
//    @Test
//    @DisplayName("Should return 403 FORBIDDEN when AuthenticationManager throws DisabledException")
//    void login_whenAuthManagerThrowsDisabledException_shouldReturnForbidden() {
//        when(userRepository.findByEmail("disabled@portal.com")).thenReturn(Optional.empty());
//        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
//                .thenThrow(new DisabledException("User is disabled"));
//
//        ResponseEntity<?> response = authController.login(Map.of(
//                "email", "disabled@portal.com",
//                "password", "123456"
//        ));
//
//        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
//        @SuppressWarnings("unchecked")
//        Map<String, String> body = (Map<String, String>) response.getBody();
//        assertThat(body).containsEntry("message", "Your account has been deactivated. Please contact your administrator.");
//    }
//
//    @Test
//    @DisplayName("Should return 200 OK with token when user is active and credentials are valid")
//    void login_whenActiveUser_shouldReturnOk() {
//        User activeUser = new User();
//        activeUser.setId(10L);
//        activeUser.setEmail("active@portal.com");
//        activeUser.setRole(Role.DEVELOPER);
//        activeUser.setState(true);
//
//        CustomUserDetails userDetails = new CustomUserDetails(activeUser);
//        UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
//
//        when(userRepository.findByEmail("active@portal.com")).thenReturn(Optional.of(activeUser));
//        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class))).thenReturn(authToken);
//        when(jwtService.generateToken(userDetails)).thenReturn("mockJwtToken");
//
//        ResponseEntity<?> response = authController.login(Map.of(
//                "email", "active@portal.com",
//                "password", "123456"
//        ));
//
//        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
//        @SuppressWarnings("unchecked")
//        Map<String, Object> body = (Map<String, Object>) response.getBody();
//        assertThat(body).containsEntry("token", "mockJwtToken");
//        assertThat(body).containsEntry("id", 10L);
//        assertThat(body).containsEntry("email", "active@portal.com");
//        assertThat(body).containsEntry("role", "ROLE_DEVELOPER");
//    }
//
//    @Test
//    @DisplayName("Should return all active squads in /me when user is TEAM_LEADER")
//    void me_whenTeamLeader_shouldReturnAllActiveSquads() {
//        User leader = new User();
//        leader.setId(1L);
//        leader.setName("TL User");
//        leader.setEmail("tl@portal.com");
//        leader.setRole(Role.TEAM_LEADER);
//        leader.setState(true);
//        leader.setSquads(java.util.Collections.emptyList());
//
//        com.intern.team_activity_portal.Entity.Squad s1 = new com.intern.team_activity_portal.Entity.Squad();
//        s1.setId(101L);
//        s1.setName("Alpha");
//        s1.setUsers(java.util.Collections.emptyList());
//
//        when(userRepository.findByEmail("tl@portal.com")).thenReturn(Optional.of(leader));
//        when(squadRepository.findAllByDeletedFalse()).thenReturn(List.of(s1));
//
//        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken("tl@portal.com", null);
//        ResponseEntity<?> response = authController.me(auth);
//
//        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
//        @SuppressWarnings("unchecked")
//        Map<String, Object> body = (Map<String, Object>) response.getBody();
//        assertThat(body).containsEntry("email", "tl@portal.com");
//        @SuppressWarnings("unchecked")
//        List<Map<String, Object>> squads = (List<Map<String, Object>>) body.get("squads");
//        assertThat(squads).hasSize(1);
//        assertThat(squads.get(0)).containsEntry("id", 101L);
//        assertThat(squads.get(0)).containsEntry("name", "Alpha");
//    }
//
//    @Test
//    @DisplayName("Should register TEAM_LEADER without squadIds when caller is SUPER_ADMIN")
//    void register_whenTeamLeaderWithoutSquads_shouldSucceed() {
//        org.springframework.security.core.Authentication auth = new UsernamePasswordAuthenticationToken(
//                "superadmin@portal.com",
//                null,
//                List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_SUPER_ADMIN"))
//        );
//        org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(auth);
//
//        try {
//            when(userRepository.findByEmail("newtl@portal.com")).thenReturn(Optional.empty());
//            when(passwordEncoder.encode("123456")).thenReturn("hashed123456");
//
//            Map<String, Object> req = Map.of(
//                    "name", "New TL",
//                    "email", "newtl@portal.com",
//                    "role", "TEAM_LEADER"
//            );
//
/// /            ResponseEntity<?> response = authController.registerUser(req);
//            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
//            assertThat(response.getBody().toString()).contains("Account created successfully");
//        } finally {
//            org.springframework.security.core.context.SecurityContextHolder.clearContext();
//        }
//    }
//}
