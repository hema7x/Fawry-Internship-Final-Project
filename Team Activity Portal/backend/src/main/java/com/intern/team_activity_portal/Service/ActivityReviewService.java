package com.intern.team_activity_portal.Service;

import com.intern.team_activity_portal.Dto.ActivityReviewDto;
import com.intern.team_activity_portal.Entity.*;
import com.intern.team_activity_portal.Enum.Action;
import com.intern.team_activity_portal.Enum.ActivityStatus;
import com.intern.team_activity_portal.Enum.NotificationType;
import com.intern.team_activity_portal.Enum.Role;
import com.intern.team_activity_portal.Exception.ResourceNotFoundException;
import com.intern.team_activity_portal.Mapper.ActivityLogMapper;
import com.intern.team_activity_portal.Mapper.ActivityReviewMapper;
import com.intern.team_activity_portal.Repositories.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class ActivityReviewService {

    private final ActivityReviewRepository activityReviewRepository;
    private final ActivityRepository activityRepository;
    private final ActivityReviewMapper activityReviewMapper;
    private final UserRepository userRepository;
    private final ActivityLogRepository activityLogRepository;
    private final ActivityLogMapper activityLogMapper;
    private final ActivityTypeRepository activityTypeRepository;
    private final NotificationService notificationService;

    public ActivityReviewDto createReview(ActivityReviewDto reviewDto, String reviewerEmail) {
        User reviewer = findReviewerByEmail(reviewerEmail);
        Activity activity = findActivityById(reviewDto.getActivityId());

        checkCanReview(reviewer, activity);
        checkPendingReview(activity);
        checkReviewInput(reviewDto);

        applyReviewDecision(activity, reviewDto);
        activityRepository.save(activity);

        ActivityReview savedReview = saveReview(activity, reviewer, reviewDto);

        logActivity(activity, "REVIEWED", reviewer, "Activity reviewed as " + reviewDto.getAction()
                + (reviewDto.getComment() != null ? ": " + reviewDto.getComment() : ""));

        if (activity.getDeveloper() != null && !activity.getDeveloper().getId().equals(reviewer.getId())) {
            String statusText = switch (reviewDto.getAction()) {
                case APPROVED -> "approved";
                case REJECTED -> "rejected";
                case MODIFIED -> "modified";
                case MODIFIED_APPROVED -> "modified and approved";
            };
            String commentText = (reviewDto.getComment() != null && !reviewDto.getComment().isBlank())
                    ? " (" + reviewDto.getComment() + ")"
                    : "";
            String message = "Your activity '" + activity.getScope() + "' was " + statusText + " by " + reviewer.getName() + commentText;
            notificationService.sendNotification(activity.getDeveloper(), NotificationType.ACTIVITY_REVIEWED, message, activity.getId());
        }

        return activityReviewMapper.toDto(savedReview);
    }

    @Transactional(readOnly = true)
    public List<ActivityReviewDto> getReviewsByActivityId(Long activityId, User currentUser) {
        Activity activity = findActivityById(activityId);

        checkReviewAccess(activity, currentUser);

        return activityReviewRepository.findByActivityIdWithRelations(activityId).stream()
                .map(activityReviewMapper::toDto)
                .toList();
    }

    private User findReviewerByEmail(String reviewerEmail) {
        return userRepository.findByEmail(reviewerEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Reviewer not found"));
    }

    private Activity findActivityById(Long activityId) {
        return activityRepository.findById(activityId)
                .orElseThrow(() -> new ResourceNotFoundException("Activity not found with id: " + activityId));
    }

    private void checkCanReview(User reviewer, Activity activity) {
        if (reviewer.getRole() == Role.TEAM_LEADER || reviewer.getRole() == Role.SUPER_ADMIN) {
            return;
        }

        if (reviewer.getRole() == Role.CHAPTER_LEADER) {
            if (activity.getSquad() != null && activity.getSquad().getChapterLead() != null
                    && activity.getSquad().getChapterLead().getId().equals(reviewer.getId())) {
                return;
            }
            throw new AccessDeniedException("Security Alert: You can review only activities in squads you actively lead");
        }

        throw new AccessDeniedException("Security Alert: You do not have permission to review activities");
    }

    private void checkPendingReview(Activity activity) {
        if (activity.getStatus() != ActivityStatus.PENDING_REVIEW) {
            throw new IllegalStateException("Only activities pending review can be reviewed");
        }
    }

    private void checkReviewAccess(Activity activity, User currentUser) {
        boolean isOwner = activity.getDeveloper().getId().equals(currentUser.getId());

        if (currentUser.getRole() != Role.TEAM_LEADER && currentUser.getRole() != Role.SUPER_ADMIN
                && !isOwner && !isSquadMember(currentUser, activity)) {
            throw new AccessDeniedException("Security Alert: You cannot view these reviews");
        }
    }

    private boolean isSquadMember(User user, Activity activity) {
        return user.getSquads().stream()
                .anyMatch(squad -> squad.getId().equals(activity.getSquad().getId()));
    }

    private void checkReviewInput(ActivityReviewDto reviewDto) {
        boolean requiresComment = reviewDto.getAction() == Action.REJECTED || reviewDto.getAction() == Action.MODIFIED;

        if (requiresComment && (reviewDto.getComment() == null || reviewDto.getComment().isBlank())) {
            throw new IllegalArgumentException("A comment is required for rejection or modification.");
        }

        if ((reviewDto.getAction() == Action.MODIFIED || reviewDto.getAction() == Action.MODIFIED_APPROVED)
                && reviewDto.getModifiedDuration() != null
                && reviewDto.getModifiedDuration().signum() <= 0) {
            throw new IllegalArgumentException("Modified duration must be positive");
        }
    }

    private void applyReviewDecision(Activity activity, ActivityReviewDto reviewDto) {
        if (reviewDto.getAction() == Action.MODIFIED || reviewDto.getAction() == Action.MODIFIED_APPROVED) {
            if (reviewDto.getModifiedDuration() != null) {
                applyModifiedDuration(activity, reviewDto.getModifiedDuration());
            }
            if (reviewDto.getActivityTypeId() != null) {
                ActivityType type = activityTypeRepository.findById(reviewDto.getActivityTypeId())
                        .orElseThrow(() -> new ResourceNotFoundException("Activity type not found with id: " + reviewDto.getActivityTypeId()));
                activity.setActivityType(type);
                activity.setWeight(type.getWeight());
                if (activity.getDuration() != null && activity.getWeight() != null) {
                    activity.setPoints(activity.getDuration().multiply(activity.getWeight()));
                }
            }
            if (reviewDto.getScope() != null && !reviewDto.getScope().isBlank()) {
                activity.setScope(reviewDto.getScope().trim());
            }
            if (reviewDto.getDescription() != null && !reviewDto.getDescription().isBlank()) {
                activity.setDescription(reviewDto.getDescription().trim());
            }
            if (reviewDto.getUserStoryUrl() != null) {
                activity.setUserStoryUrl(reviewDto.getUserStoryUrl().trim().isEmpty() ? null : reviewDto.getUserStoryUrl().trim());
            }
            if (reviewDto.getDate() != null) {
                activity.setDate(reviewDto.getDate());
            }
        }

        activity.setStatus(resolveNewStatus(reviewDto.getAction()));
    }

    private void applyModifiedDuration(Activity activity, BigDecimal newDuration) {
        if (newDuration == null || newDuration.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Modified duration must be greater than zero.");
        }

        activity.setDuration(newDuration);
        BigDecimal weight = activity.getWeight() != null ? activity.getWeight() : BigDecimal.ONE;
        activity.setPoints(newDuration.multiply(weight));
    }

    private ActivityStatus resolveNewStatus(Action action) {
        return switch (action) {
            case APPROVED -> ActivityStatus.APPROVED;
            case REJECTED -> ActivityStatus.REJECTED;
            case MODIFIED -> ActivityStatus.DRAFT;
            case MODIFIED_APPROVED -> ActivityStatus.MODIFIED_APPROVED;
        };
    }

    private ActivityReview saveReview(Activity activity, User reviewer, ActivityReviewDto reviewDto) {
        ActivityReview review = activityReviewMapper.toEntity(reviewDto, activity, reviewer);
        review.setReviewedAt(LocalDateTime.now());
        return activityReviewRepository.save(review);
    }

    private void logActivity(Activity activity, String actionType, User user, String description) {
        ActivityLog log = new ActivityLog();
        log.setActivity(activity);
        log.setActionType(actionType);
        String performer = "System";
        if (user != null) {
            performer = user.getName() != null && !user.getName().isBlank() ? user.getName() : (user.getEmail() != null ? user.getEmail() : "Unknown");
        }
        log.setPerformedBy(performer);
        log.setDescription(description);
        log.setTimestamp(LocalDateTime.now());
        activityLogRepository.save(log);
    }
}