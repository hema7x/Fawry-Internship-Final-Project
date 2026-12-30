package com.intern.team_activity_portal.controller;

import com.intern.team_activity_portal.Dto.ActivityDto;
import com.intern.team_activity_portal.Dto.ActivityLogDto;
import com.intern.team_activity_portal.Entity.User;
import com.intern.team_activity_portal.Repositories.UserRepository;
import com.intern.team_activity_portal.Service.ActivityService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/activity")
@Transactional
public class ActivityController {
    private final ActivityService activityService;
    private final UserRepository userRepository;

    public ActivityController(ActivityService activityService, UserRepository userRepository) {
        this.activityService = activityService;
        this.userRepository = userRepository;
    }

    private User currentUser(Authentication authentication) {
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    @PostMapping("/add")
    public ResponseEntity<?> addActivity(@Valid @RequestBody ActivityDto activityDto, Authentication authentication) {
        ActivityDto created = activityService.addActivity(activityDto, currentUser(authentication));
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/viewall")
    public ResponseEntity<Page<ActivityDto>> getAllActivities(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sortDir) {
        Page<ActivityDto> activities = activityService.getAllActivities(page, size, sortDir);
        return ResponseEntity.status(HttpStatus.OK).body(activities);
    }

    @PatchMapping("/update/{id}")
    public ResponseEntity<ActivityDto> updateActivity(@PathVariable("id") Long id, @Valid @RequestBody ActivityDto activityDto, Authentication authentication) {
        ActivityDto updated = activityService.updateActivity(id, activityDto, currentUser(authentication));
        return ResponseEntity.status(HttpStatus.OK).body(updated);
    }

    @GetMapping("/developer/{developerId}")
    public ResponseEntity<List<ActivityDto>> getActivitiesByDeveloper(@PathVariable("developerId") Long developerId, Authentication authentication) {
        activityService.checkViewDeveloperActivities(developerId, currentUser(authentication));
        List<ActivityDto> activities = activityService.getActivitiesByDeveloperId(developerId);
        return ResponseEntity.status(HttpStatus.OK).body(activities);
    }

    @GetMapping("/squad/{squadId}")
    public ResponseEntity<List<ActivityDto>> getActivitiesBySquad(@PathVariable("squadId") Long squadId, Authentication authentication) {
        activityService.checkSquadAccess(squadId, currentUser(authentication));
        List<ActivityDto> activities = activityService.getActivitiesBySquadId(squadId);
        return ResponseEntity.status(HttpStatus.OK).body(activities);
    }

    @GetMapping("/pendingreviews")
    public ResponseEntity<List<ActivityDto>> getPendingReviews(Authentication authentication) {
        List<ActivityDto> activities = activityService.getPendingReviews(currentUser(authentication));
        return ResponseEntity.status(HttpStatus.OK).body(activities);
    }

    @PatchMapping("/{id}/submit")
    public ResponseEntity<ActivityDto> submitActivity(@PathVariable("id") Long id, Authentication authentication) {
        ActivityDto submitted = activityService.submitActivity(id, currentUser(authentication));
        return ResponseEntity.status(HttpStatus.OK).body(submitted);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ActivityDto> getActivityById(@PathVariable("id") Long id, Authentication authentication) {
        ActivityDto activity = activityService.getActivityById(id);
        return ResponseEntity.status(HttpStatus.OK).body(activity);
    }

    @DeleteMapping("/delete/{id}")
    public ResponseEntity<?> deleteActivity(@PathVariable("id") Long id, Authentication authentication) {
        activityService.deleteActivity(id, currentUser(authentication));
        return ResponseEntity.status(HttpStatus.OK).body("Activity deleted successfully");
    }

    @GetMapping("/{id}/logs")
    public ResponseEntity<List<ActivityLogDto>> getActivityLogs(
            @PathVariable("id") Long id,
            Authentication authentication
    ) {
        List<ActivityLogDto> logs = activityService.getActivityLogs(id);
        return ResponseEntity.status(HttpStatus.OK).body(logs);
    }
}