package com.intern.team_activity_portal.Service;

import com.intern.team_activity_portal.Dto.UserDto;
import com.intern.team_activity_portal.Entity.Squad;
import com.intern.team_activity_portal.Entity.User;
import com.intern.team_activity_portal.Enum.Role;
import com.intern.team_activity_portal.Mapper.SquadMapper;
import com.intern.team_activity_portal.Mapper.UserMapper;
import com.intern.team_activity_portal.Repositories.SquadRepository;
import com.intern.team_activity_portal.Repositories.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceGovernanceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private SquadService squadService;

    @Mock
    private UserMapper userMapper;

    @Mock
    private SquadRepository squadRepository;

    @Mock
    private SquadMapper squadMapper;

    @InjectMocks
    private UserService userService;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void authenticateAs(String role) {
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                "testUser",
                null,
                List.of(new SimpleGrantedAuthority("ROLE_" + role))
        );
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @Test
    void assignTeamLeader_shouldFail_whenCallerIsNotSuperAdmin() {
        authenticateAs("TEAM_LEADER");

        User developer = new User();
        developer.setId(1L);
        developer.setRole(Role.DEVELOPER);

        UserDto updateDto = new UserDto();
        updateDto.setRole(Role.TEAM_LEADER);

        when(userRepository.findById(1L)).thenReturn(Optional.of(developer));

        assertThrows(AccessDeniedException.class, () -> userService.updateUser(1L, updateDto));
        verify(userRepository, never()).save(any());
    }

    @Test
    void assignTeamLeader_shouldSucceed_whenCallerIsSuperAdmin() {
        authenticateAs("SUPER_ADMIN");

        User developer = new User();
        developer.setId(1L);
        developer.setRole(Role.DEVELOPER);

        UserDto updateDto = new UserDto();
        updateDto.setRole(Role.TEAM_LEADER);

        when(userRepository.findById(1L)).thenReturn(Optional.of(developer));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(userMapper.toDto(any(User.class))).thenReturn(new UserDto());

        UserDto result = userService.updateUser(1L, updateDto);

        assertNotNull(result);
        assertEquals(Role.TEAM_LEADER, developer.getRole());
        verify(userRepository).save(developer);
    }

    @Test
    void updateUser_shouldFail_whenTeamLeaderTriesToModifyAnotherTeamLeader() {
        authenticateAs("TEAM_LEADER");

        User targetLeader = new User();
        targetLeader.setId(2L);
        targetLeader.setRole(Role.TEAM_LEADER);

        when(userRepository.findById(2L)).thenReturn(Optional.of(targetLeader));

        UserDto updateRequest = new UserDto();
        updateRequest.setName("Updated Name");

        assertThrows(AccessDeniedException.class, () -> userService.updateUser(2L, updateRequest));
        verify(userRepository, never()).save(any());
    }

    @Test
    void updateUser_shouldSucceed_whenSuperAdminModifiesTeamLeader() {
        authenticateAs("SUPER_ADMIN");

        User targetLeader = new User();
        targetLeader.setId(2L);
        targetLeader.setName("Old Name");
        targetLeader.setRole(Role.TEAM_LEADER);

        when(userRepository.findById(2L)).thenReturn(Optional.of(targetLeader));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(userMapper.toDto(any(User.class))).thenReturn(new UserDto());

        UserDto updateRequest = new UserDto();
        updateRequest.setName("New Name");

        UserDto result = userService.updateUser(2L, updateRequest);

        assertNotNull(result);
        assertEquals("New Name", targetLeader.getName());
        verify(userRepository).save(targetLeader);
    }

    @Test
    void updateUser_shouldFail_whenAssigningSuperAdminRole() {
        authenticateAs("SUPER_ADMIN");

        User developer = new User();
        developer.setId(3L);
        developer.setRole(Role.DEVELOPER);

        when(userRepository.findById(3L)).thenReturn(Optional.of(developer));

        UserDto updateRequest = new UserDto();
        updateRequest.setRole(Role.SUPER_ADMIN);

        assertThrows(AccessDeniedException.class, () -> userService.updateUser(3L, updateRequest));
    }

    @Test
    void deactivateUser_shouldFail_whenTeamLeaderTriesToDeactivateTeamLeader() {
        authenticateAs("TEAM_LEADER");

        User targetLeader = new User();
        targetLeader.setId(2L);
        targetLeader.setRole(Role.TEAM_LEADER);
        targetLeader.setState(true);

        when(userRepository.findById(2L)).thenReturn(Optional.of(targetLeader));

        assertThrows(AccessDeniedException.class, () -> userService.deactivateUser(2L));
        verify(userRepository, never()).save(any());
    }

    @Test
    void deactivateUser_shouldSucceed_whenSuperAdminDeactivatesTeamLeader() {
        authenticateAs("SUPER_ADMIN");

        User targetLeader = new User();
        targetLeader.setId(2L);
        targetLeader.setRole(Role.TEAM_LEADER);
        targetLeader.setState(true);

        when(userRepository.findById(2L)).thenReturn(Optional.of(targetLeader));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        userService.deactivateUser(2L);

        assertFalse(targetLeader.getState());
        verify(userRepository).save(targetLeader);
    }

    @Test
    void getAllUsers_shouldDynamicallyPopulateSquadIds_forTeamLeaderAndSuperAdmin() {
        Squad s1 = new Squad();
        s1.setId(10L);
        Squad s2 = new Squad();
        s2.setId(20L);
        when(squadRepository.findAllByDeletedFalse()).thenReturn(List.of(s1, s2));

        User leader = new User();
        leader.setId(1L);
        leader.setRole(Role.TEAM_LEADER);

        User dev = new User();
        dev.setId(2L);
        dev.setRole(Role.DEVELOPER);

        UserDto leaderDto = new UserDto();
        leaderDto.setId(1L);
        leaderDto.setRole(Role.TEAM_LEADER);

        UserDto devDto = new UserDto();
        devDto.setId(2L);
        devDto.setRole(Role.DEVELOPER);
        devDto.setSquadIds(List.of(10L));

        when(userRepository.findAllWithSquads()).thenReturn(List.of(leader, dev));
        when(userMapper.toDto(leader)).thenReturn(leaderDto);
        when(userMapper.toDto(dev)).thenReturn(devDto);

        List<UserDto> results = userService.getAllUsers();

        assertEquals(2, results.size());
        assertEquals(List.of(10L, 20L), results.get(0).getSquadIds());
        assertEquals(List.of(10L), results.get(1).getSquadIds());
    }

    @Test
    void updateUser_shouldClearSquadsAndPopulateActiveSquads_whenUserIsTeamLeader() {
        authenticateAs("SUPER_ADMIN");

        Squad activeSquad = new Squad();
        activeSquad.setId(99L);
        when(squadRepository.findAllByDeletedFalse()).thenReturn(List.of(activeSquad));

        User leader = new User();
        leader.setId(5L);
        leader.setRole(Role.TEAM_LEADER);
        leader.setSquads(new java.util.ArrayList<>(List.of(activeSquad)));

        UserDto updateDto = new UserDto();
        updateDto.setName("Updated Leader");

        UserDto resultDto = new UserDto();
        resultDto.setId(5L);
        resultDto.setRole(Role.TEAM_LEADER);

        when(userRepository.findById(5L)).thenReturn(Optional.of(leader));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(userMapper.toDto(any(User.class))).thenReturn(resultDto);

        UserDto updated = userService.updateUser(5L, updateDto);

        assertTrue(leader.getSquads().isEmpty());
        assertEquals(List.of(99L), updated.getSquadIds());
    }
}
