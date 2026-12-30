package com.intern.team_activity_portal.Service;

import com.intern.team_activity_portal.Dto.UserDto;
import com.intern.team_activity_portal.Entity.Squad;
import com.intern.team_activity_portal.Entity.User;
import com.intern.team_activity_portal.Enum.NotificationType;
import com.intern.team_activity_portal.Enum.Role;
import com.intern.team_activity_portal.Exception.InvalidCredentialsException;
import com.intern.team_activity_portal.Exception.ResourceNotFoundException;
import com.intern.team_activity_portal.Mapper.UserMapper;
import com.intern.team_activity_portal.Repositories.SquadRepository;
import com.intern.team_activity_portal.Repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final SquadService squadService;
    private final UserMapper userMapper;
    private final SquadRepository squadRepository;
    private final NotificationService notificationService;

    public void deactivateUser(Long id) {
        setUserState(id, false);
    }

    public void reactivateUser(Long id) {
        setUserState(id, true);
    }

    public void changePassword(Long userId, String oldPassword, String newPassword) {
        User user = findUserById(userId);

        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            throw new InvalidCredentialsException("Incorrect old password!");
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
    }

    @Transactional(readOnly = true)
    public List<UserDto> getAllUsers() {
        List<Long> activeSquadsIds = squadRepository.findAllByDeletedFalse().stream()
                .map(Squad::getId)
                .toList();

        return userRepository.findAllWithSquads().stream()
                .map(u -> {
                    UserDto dto = userMapper.toDto(u);
                    if (u.getRole() == Role.TEAM_LEADER || u.getRole() == Role.SUPER_ADMIN) {
                        dto.setSquadIds(activeSquadsIds);
                    }
                    return dto;
                })
                .toList();
    }

    public UserDto updateUser(Long id, UserDto userDto) {
        User user = findUserById(id);
        validateCanModifyOrDeactivate(user);

        applyBasicFields(user, userDto);
        applySquadUpdates(user, userDto);

        User updatedUser = userRepository.save(user);
        UserDto resultDto = userMapper.toDto(updatedUser);

        if (updatedUser.getRole() == Role.TEAM_LEADER || updatedUser.getRole() == Role.SUPER_ADMIN) {
            List<Long> activeSquadsIds = squadRepository.findAllByDeletedFalse().stream()
                    .map(Squad::getId)
                    .toList();
            resultDto.setSquadIds(activeSquadsIds);
        }

        return resultDto;
    }

    private void setUserState(Long id, boolean state) {
        User user = findUserById(id);
        validateCanModifyOrDeactivate(user);

        user.setState(state);
        userRepository.save(user);
    }

    private void applyBasicFields(User user, UserDto userDto) {
        if (userDto.getName() != null) {
            user.setName(userDto.getName());
        }

        if (userDto.getEmail() != null) {
            user.setEmail(userDto.getEmail());
        }

        if (userDto.getRole() != null && userDto.getRole() != user.getRole()) {
            if (userDto.getRole() == Role.SUPER_ADMIN) {
                throw new AccessDeniedException("Cannot assign SUPER_ADMIN role.");
            }

            if (userDto.getRole() == Role.TEAM_LEADER && !isCurrentSuperAdmin()) {
                throw new AccessDeniedException("Only SUPER_ADMIN can assign TEAM_LEADER role.");
            }

            user.setRole(userDto.getRole());
        }
    }

    private void applySquadUpdates(User user, UserDto userDto) {
        if (user.getRole() == Role.TEAM_LEADER || user.getRole() == Role.SUPER_ADMIN) {
            user.getSquads().clear();
            return;
        }

        if (userDto.getSquadIds() != null) {
            List<Long> oldSquadIds = user.getSquads() != null
                    ? user.getSquads().stream().map(Squad::getId).toList()
                    : List.of();

            List<Squad> squads = squadService.getSquadsByIds(userDto.getSquadIds());
            user.getSquads().clear();
            user.getSquads().addAll(squads);

            for (Squad squad : squads) {
                if (!oldSquadIds.contains(squad.getId())) {
                    notificationService.sendNotification(
                            user,
                            NotificationType.MEMBER_ADDED_TO_SQUAD,
                            "You were added to squad: " + squad.getName(),
                            squad.getId()
                    );
                    notificationService.notifyChapterLead(
                            squad,
                            NotificationType.MEMBER_ADDED_TO_SQUAD,
                            user.getName() + " was added to your squad: " + squad.getName(),
                            squad.getId(),
                            user.getId()
                    );
                }
            }
        }
    }

    private User findUserById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }

    private void validateCanModifyOrDeactivate(User targetUser) {
        if (targetUser.getRole() == Role.SUPER_ADMIN) {
            throw new AccessDeniedException("Modifying or deactivating SUPER_ADMIN is not allowed.");
        }

        if (targetUser.getRole() == Role.TEAM_LEADER && !isCurrentSuperAdmin()) {
            throw new AccessDeniedException("Only SUPER_ADMIN can modify or deactivate a Team Leader.");
        }
    }

    private boolean isCurrentSuperAdmin() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth == null) {
            return false;
        }

        return auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_SUPER_ADMIN"));
    }
}