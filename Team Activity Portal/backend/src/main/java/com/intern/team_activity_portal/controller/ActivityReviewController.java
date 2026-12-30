package com.intern.team_activity_portal.controller;

import com.intern.team_activity_portal.Dto.ActivityReviewDto;
import com.intern.team_activity_portal.Entity.User;
import com.intern.team_activity_portal.Repositories.UserRepository;
import com.intern.team_activity_portal.Service.ActivityReviewService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/review")
public class ActivityReviewController {
    private final ActivityReviewService activityReviewService;
    private final UserRepository userRepository;

    public ActivityReviewController(ActivityReviewService activityReviewService, UserRepository userRepository) {
        this.activityReviewService = activityReviewService;
        this.userRepository = userRepository;
    }

    @PostMapping("/add")
    public ResponseEntity<ActivityReviewDto> addReview(@Valid @RequestBody ActivityReviewDto activityReviewDto, Authentication authentication) {

        ActivityReviewDto created = activityReviewService.createReview(activityReviewDto, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/viewReviewByActivity/{id}")
    public ResponseEntity<List<ActivityReviewDto>> getReviewsByActivity(@PathVariable("id") Long id, Authentication authentication) {
        User currentUser = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        List<ActivityReviewDto> reviews = activityReviewService.getReviewsByActivityId(id, currentUser);
        return ResponseEntity.status(HttpStatus.OK).body(reviews);
    }
}
