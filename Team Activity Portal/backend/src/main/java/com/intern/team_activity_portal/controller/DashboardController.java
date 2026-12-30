package com.intern.team_activity_portal.controller;

import com.intern.team_activity_portal.Dto.DashboardDto;
import com.intern.team_activity_portal.Entity.User;
import com.intern.team_activity_portal.Repositories.UserRepository;
import com.intern.team_activity_portal.Service.DashboardService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;
    private final UserRepository userRepository;

    public DashboardController(DashboardService dashboardService, UserRepository userRepository) {
        this.dashboardService = dashboardService;
        this.userRepository = userRepository;
    }

    @GetMapping("/developer/{developerId}")
    public ResponseEntity<?> getDeveloperDashboard(@PathVariable Long developerId, Authentication authentication) {
        User currentUser = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (!currentUser.getId().equals(developerId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Access Denied: You can only view your own Dashboard");
        }

        return ResponseEntity.ok(dashboardService.getDeveloperDashboard(developerId));
    }

    @GetMapping("/chapter-leader")
    @Transactional
    public ResponseEntity<?> getChapterLeaderDashboard(Authentication authentication) {
        User currentUser = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        return ResponseEntity.ok(dashboardService.getChapterLeaderDashboard(currentUser));
    }

    @GetMapping("/team-leader")
    public ResponseEntity<DashboardDto> getTeamLeaderDashboard() {
        return ResponseEntity.ok(dashboardService.getTeamLeaderDashboard());
    }


}