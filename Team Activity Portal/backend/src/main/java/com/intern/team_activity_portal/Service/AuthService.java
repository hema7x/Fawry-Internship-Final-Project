package com.intern.team_activity_portal.Service;

import com.intern.team_activity_portal.Dto.LoginRequest;
import com.intern.team_activity_portal.Dto.RegisterRequest;
import com.intern.team_activity_portal.Entity.Squad;
import com.intern.team_activity_portal.Entity.User;
import com.intern.team_activity_portal.Enum.NotificationType;
import com.intern.team_activity_portal.Enum.Role;
import com.intern.team_activity_portal.Repositories.SquadRepository;
import com.intern.team_activity_portal.Repositories.UserRepository;
import com.intern.team_activity_portal.Security.CustomUserDetails;
import com.intern.team_activity_portal.Security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.*;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final SquadRepository squadRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final NotificationService notificationService;

    @Transactional
    public String RegisterUser(RegisterRequest requestData) {
        String email = requestData.getEmail();
        Role requestedRole = Role.valueOf(requestData.getRole());

        if (requestedRole == Role.SUPER_ADMIN) {
            throw new RuntimeException("Creating SUPER_ADMIN accounts is strictly forbidden!");
        }

        if (requestedRole == Role.TEAM_LEADER) {
            Authentication auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
            boolean isSuperAdmin = auth != null && auth.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_SUPER_ADMIN"));

            if (!isSuperAdmin) {
                throw new RuntimeException("Only SUPER_ADMIN can register Team Leaders!");
            }
        }
        if (userRepository.findByEmail(email).isPresent()) {
            throw new RuntimeException("This email is already registered!");
        }

        User user = new User();
        user.setName(requestData.getName());
        user.setEmail(email);
        user.setRole(requestedRole);
        user.setState(true);
        user.setJoinedDate(java.time.LocalDate.now());

        String defaultPassword = "123456";
        user.setPassword(passwordEncoder.encode(defaultPassword));
        List<Long> RequestedSquadIds = requestData.getSquadIds();
        List<Squad> squads = new ArrayList<>();
        if (requestedRole != Role.TEAM_LEADER && RequestedSquadIds != null && !RequestedSquadIds.isEmpty()) {
            squads = squadRepository.findAllById(RequestedSquadIds);
            user.setSquads(squads);
        }

        User savedUser = userRepository.save(user);

        notificationService.notifyLeadership(
                NotificationType.NEW_USER_REGISTERED,
                "New team member registered: " + savedUser.getName() + " (" + savedUser.getRole() + ")",
                savedUser.getId(),
                null
        );

        for (Squad squad : squads) {
            notificationService.sendNotification(
                    savedUser,
                    NotificationType.MEMBER_ADDED_TO_SQUAD,
                    "You were added to squad: " + squad.getName(),
                    squad.getId()
            );
            notificationService.notifyChapterLead(
                    squad,
                    NotificationType.MEMBER_ADDED_TO_SQUAD,
                    savedUser.getName() + " joined your squad: " + squad.getName(),
                    squad.getId(),
                    savedUser.getId()
            );
        }

        return "Account created successfully! The default password is: " + defaultPassword;
    }

    public Map<String, Object> login(@RequestBody LoginRequest loginRequest) {
        String email = loginRequest.getEmail();
        var userOptional = userRepository.findByEmail(email);
        if (userOptional.isPresent() && Boolean.FALSE.equals(userOptional.get().getState())) {
            throw new RuntimeException("Your account has been deactivated. Please contact your administrator.");
        }

        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(email, loginRequest.getPassword())
            );
        } catch (org.springframework.security.authentication.DisabledException |
                 org.springframework.security.authentication.LockedException e) {
            throw new RuntimeException("Your account has been deactivated. Please contact your administrator.");
        }

        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        String token = jwtService.generateToken(userDetails);

        User user = userOptional.orElseGet(() -> userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found")));

        Map<String, Object> response = buildUserProfileData(user);
        response.put("token", token);
        response.put("role", userDetails.getAuthorities().iterator().next().getAuthority());

        return response;
    }


    public List<Map<String, Object>> getUsersList() {

        List<Map<String, Object>> usersList = new ArrayList<>();

        for (User user : userRepository.findAll()) {
            Map<String, Object> userData = new LinkedHashMap<>();
            userData.put("email", user.getEmail());
            userData.put("name", user.getName());
            userData.put("role", user.getRole().name());
            userData.put("state", user.getState());

            usersList.add(userData);
        }

        return usersList;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getCurrentUser(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        return buildUserProfileData(user);
    }

    private Map<String, Object> buildUserProfileData(User user) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("id", user.getId());
        body.put("name", user.getName());
        body.put("email", user.getEmail());
        body.put("role", user.getRole().name());
        body.put("state", user.getState());
        body.put("joinedDate", user.getJoinedDate() != null ? user.getJoinedDate().toString() : null);

        List<Map<String, Object>> squads = new ArrayList<>();

        List<Squad> userSquads;
        if (user.getRole() == Role.TEAM_LEADER || user.getRole() == Role.SUPER_ADMIN) {
            userSquads = squadRepository.findAllByDeletedFalse();
        } else {
            userSquads = user.getSquads() != null
                    ? user.getSquads().stream()
                    .filter(s -> s.getDeleted() == null || !s.getDeleted())
                    .toList()
                    : Collections.emptyList();
        }

        for (Squad squad : userSquads) {
            Map<String, Object> squadData = new LinkedHashMap<>();
            squadData.put("id", squad.getId());
            squadData.put("name", squad.getName());
            squadData.put("chapterLeadId", squad.getChapterLead() != null ? squad.getChapterLead().getId() : null);
            squadData.put("chapterLeadName", squad.getChapterLead() != null ? squad.getChapterLead().getName() : null);

            boolean isSquadLeader = user.getRole() == Role.TEAM_LEADER
                    || user.getRole() == Role.SUPER_ADMIN
                    || (squad.getChapterLead() != null && squad.getChapterLead().getId().equals(user.getId()));

            if (isSquadLeader) {
                List<Map<String, Object>> members = new ArrayList<>();
                if (squad.getUsers() != null) {
                    for (User member : squad.getUsers()) {
                        if (member.getState() == null || member.getState()) {
                            Map<String, Object> m = new LinkedHashMap<>();
                            m.put("id", member.getId());
                            m.put("name", member.getName());
                            m.put("email", member.getEmail());
                            m.put("role", member.getRole().name());
                            members.add(m);
                        }
                    }
                }
                squadData.put("members", members);
            }
            squads.add(squadData);
        }
        body.put("squads", squads);

        return body;
    }
}
