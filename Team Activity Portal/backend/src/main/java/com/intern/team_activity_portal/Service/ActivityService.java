package com.intern.team_activity_portal.Service;

import com.intern.team_activity_portal.Config.PaginationProperties;
import com.intern.team_activity_portal.Dto.ActivityDto;
import com.intern.team_activity_portal.Dto.ActivityLogDto;
import com.intern.team_activity_portal.Dto.ActivityReviewDto;
import com.intern.team_activity_portal.Entity.*;
import com.intern.team_activity_portal.Enum.Action;
import com.intern.team_activity_portal.Enum.ActivityStatus;
import com.intern.team_activity_portal.Enum.NotificationType;
import com.intern.team_activity_portal.Enum.Role;
import com.intern.team_activity_portal.Exception.ResourceNotFoundException;
import com.intern.team_activity_portal.Mapper.ActivityLogMapper;
import com.intern.team_activity_portal.Mapper.ActivityMapper;
import com.intern.team_activity_portal.Mapper.ActivityReviewMapper;
import com.intern.team_activity_portal.Repositories.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional
public class ActivityService {

    private final ActivityRepository activityRepository;
    private final UserRepository userRepository;
    private final SquadRepository squadRepository;
    private final ActivityTypeRepository activityTypeRepository;
    private final ActivityMapper activityMapper;
    private final ActivityReviewRepository activityReviewRepository;
    private final ActivityReviewMapper activityReviewMapper;
    private final PaginationProperties paginationProperties;
    private final ActivityLogRepository activityLogRepository;
    private final ActivityLogMapper activityLogMapper;
    private final NotificationService notificationService;

    public void checkViewDeveloperActivities(Long developerId, User currentUser) {
        if (isTeamLeader(currentUser) || isCurrentUser(developerId, currentUser)) {
            return;
        }

        if (isChapterLeader(currentUser)) {
            User developer = findUser(developerId);
            List<Squad> ledSquads = squadRepository.findByChapterLeadId(currentUser.getId());
            boolean belongsToLedSquad = ledSquads.stream()
                    .anyMatch(s -> (s.getUsers() != null && s.getUsers().stream().anyMatch(u -> u.getId().equals(developer.getId())))
                            || (developer.getSquads() != null && developer.getSquads().stream().anyMatch(sq -> sq.getId().equals(s.getId()))));
            if (belongsToLedSquad) {
                return;
            }
        }

        throw new AccessDeniedException("Security Alert: You do not have permission to view this developer's activities.");
    }

    public void checkSquadAccess(Long squadId, User currentUser) {
        if (isTeamLeader(currentUser)) {
            return;
        }

        if (isChapterLeader(currentUser)) {
            Squad squad = findSquad(squadId);
            if (squad.getChapterLead() != null && squad.getChapterLead().getId().equals(currentUser.getId())) {
                return;
            }
            throw new AccessDeniedException("Security Alert: You can only view activities for squads you actively lead.");
        }

        throw new AccessDeniedException("Security Alert: You do not have permission to view squad activities.");
    }

    public ActivityDto addActivity(ActivityDto requestDto, User currentUser) {
        if (requestDto.getIdempotencyKey() != null && !requestDto.getIdempotencyKey().isBlank()) {
            Optional<Activity> existing = activityRepository.findByIdempotencyKey(requestDto.getIdempotencyKey());
            if (existing.isPresent()) {
                return activityMapper.toDto(existing.get());
            }
        }

        validateActivityDate(requestDto.getDate());

        User developer = findUser(requestDto.getDeveloperId());
        Squad squad = findSquad(requestDto.getSquadId());
        assertCanLogActivityFor(currentUser, developer, squad);

        validateActivityFields(requestDto);

        ActivityType activityType = findActivityType(requestDto.getActivityTypeId());

        Activity activity = activityMapper.toEntity(requestDto, developer, squad, activityType);
        activity.setPoints(activity.getDuration().multiply(activity.getWeight()));
        activity.setCreatedDate(LocalDateTime.now());

        if (Boolean.TRUE.equals(requestDto.getSubmitForReview())) {
            activity.setSubmittedDate(LocalDateTime.now());
            if (isTeamLeader(currentUser)) {
                applyLeadershipAutoApproval(activity, currentUser);
            } else {
                activity.setStatus(ActivityStatus.PENDING_REVIEW);
            }
        } else {
            activity.setStatus(ActivityStatus.DRAFT);
        }
        activity.setIdempotencyKey(requestDto.getIdempotencyKey());

        Activity savedActivity = activityRepository.save(activity);
        logActivity(savedActivity, "CREATED", currentUser, "Activity created");

        if (savedActivity.getStatus() == ActivityStatus.APPROVED) {
            logActivity(savedActivity, "APPROVED", currentUser, "Activity auto-approved by leadership");
        }

        if (!currentUser.getId().equals(developer.getId())) {
            notificationService.sendNotification(
                    developer,
                    NotificationType.ACTIVITY_LOGGED_FOR_YOU,
                    "An activity '" + savedActivity.getScope() + "' was logged for you by " + currentUser.getName(),
                    savedActivity.getId()
            );
        }

        if (savedActivity.getStatus() == ActivityStatus.PENDING_REVIEW) {
            String msg = savedActivity.getDeveloper().getName() + " submitted an activity '" + savedActivity.getScope() + "' in squad " + squad.getName();
            notificationService.notifyChapterLead(squad, NotificationType.ACTIVITY_SUBMITTED, msg, savedActivity.getId(), currentUser.getId());
            notificationService.notifyLeadership(NotificationType.ACTIVITY_SUBMITTED, msg, savedActivity.getId(), currentUser.getId());
        }

        return activityMapper.toDto(savedActivity);
    }

    public ActivityDto submitActivity(Long id, User currentUser) {
        Activity activity = findActivity(id);

        assertCanActOnActivity(activity, currentUser);
        validateCanSubmit(activity);

        activity.setSubmittedDate(LocalDateTime.now());
        if (isTeamLeader(currentUser)) {
            applyLeadershipAutoApproval(activity, currentUser);
        } else {
            activity.setStatus(ActivityStatus.PENDING_REVIEW);
        }

        Activity savedActivity = activityRepository.save(activity);
        logActivity(savedActivity, "SUBMITTED", currentUser, "Activity submitted");

        if (savedActivity.getStatus() == ActivityStatus.APPROVED) {
            logActivity(savedActivity, "APPROVED", currentUser, "Activity auto-approved by leadership");
        }

        if (savedActivity.getStatus() == ActivityStatus.PENDING_REVIEW) {
            String squadName = savedActivity.getSquad() != null ? savedActivity.getSquad().getName() : "";
            String msg = savedActivity.getDeveloper().getName() + " submitted activity '" + savedActivity.getScope() + "' for review"
                    + (squadName.isEmpty() ? "" : " in squad " + squadName);
            notificationService.notifyChapterLead(savedActivity.getSquad(), NotificationType.ACTIVITY_SUBMITTED, msg, savedActivity.getId(), currentUser.getId());
            notificationService.notifyLeadership(NotificationType.ACTIVITY_SUBMITTED, msg, savedActivity.getId(), currentUser.getId());
        }

        return activityMapper.toDto(savedActivity);
    }

    public ActivityDto updateActivity(Long id, ActivityDto requestDto, User currentUser) {
        Activity activity = findActivity(id);

        validateCanUpdate(activity, currentUser);
        validateActivityDate(requestDto.getDate());
        validateActivityFields(requestDto);
        updateSquad(activity, requestDto, currentUser);
        updateActivityType(activity, requestDto);

        activityMapper.updateEntity(requestDto, activity);
        recalculatePoints(activity);

        Activity savedActivity = activityRepository.save(activity);
        logActivity(savedActivity, "UPDATED", currentUser, "Activity updated");

        return activityMapper.toDto(savedActivity);
    }

    @Transactional(readOnly = true)
    public Page<ActivityDto> getAllActivities(int page, Integer size, String sortDir) {
        int defaultSize = paginationProperties.getDefaultSize();
        int pageSize = (size != null && size > 0) ? size : (defaultSize > 0 ? defaultSize : 10);

        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Sort sort = Sort.by(new Sort.Order(direction, "date"), Sort.Order.desc("id"));
        Pageable pageable = PageRequest.of(page, pageSize, sort);
        Page<Activity> activityPage = activityRepository.findAllWithRelations(pageable);

        return activityPage.map(activityMapper::toDto);
    }

    @Transactional(readOnly = true)
    public List<ActivityDto> getActivitiesByDeveloperId(Long developerId) {
        return mapToDtoList(activityRepository.findByDeveloperIdWithRelations(developerId));
    }

    @Transactional(readOnly = true)
    public List<ActivityDto> getActivitiesBySquadId(Long squadId) {
        return mapToDtoList(activityRepository.findBySquadIdWithRelations(squadId));
    }

    @Transactional(readOnly = true)
    public List<ActivityDto> getPendingReviews(User currentUser) {
        if (isTeamLeader(currentUser)) {
            return getAllPendingReviews();
        }

        if (isChapterLeader(currentUser)) {
            return getChapterLeaderPendingReviews(currentUser);
        }

        throw new AccessDeniedException("Security Alert: Only leaders can view pending reviews.");
    }

    @Transactional(readOnly = true)
    public List<ActivityLogDto> getActivityLogs(Long activityId) {
        return activityLogRepository.findByActivityIdOrderByTimestampDesc(activityId).stream()
                .map(activityLogMapper::toDto)
                .toList();
    }

    public void deleteActivity(Long id, User currentUser) {
        Activity activity = findActivity(id);
        checkActivityOwnership(activity, currentUser);

        if (activity.getStatus() != ActivityStatus.DRAFT) {
            throw new IllegalStateException("Only DRAFT activities can be deleted");
        }

        // The logs reference the activity, so they must be removed first
        activityLogRepository.deleteByActivityId(id);
        activityRepository.delete(activity);
    }

    @Transactional(readOnly = true)
    public ActivityDto getActivityById(Long id) {
        Activity activity = findActivity(id);
        ActivityDto dto = activityMapper.toDto(activity);

        List<ActivityReviewDto> reviews = activityReviewRepository.findByActivityIdWithRelations(id).stream()
                .map(activityReviewMapper::toDto)
                .toList();
        dto.setReviews(reviews);

        return dto;
    }

    private void assertCanLogActivityFor(User currentUser, User targetUser, Squad squad) {
        boolean isSelf = isCurrentUser(targetUser.getId(), currentUser);

        // 1. DEVELOPER can only log for themselves
        if (!isSelf && !isChapterLeader(currentUser) && !isTeamLeader(currentUser)) {
            throw new AccessDeniedException("Security Alert: You can only log activities for yourself!");
        }

        if (isSelf) {
            return;
        }

        boolean isTargetInSquad = (squad.getChapterLead() != null && squad.getChapterLead().getId().equals(targetUser.getId()))
                || isMemberOfSquad(targetUser, squad.getId())
                || (squad.getUsers() != null && squad.getUsers().stream().anyMatch(u -> u.getId().equals(targetUser.getId())));
        if (!isTargetInSquad) {
            throw new AccessDeniedException("The target member does not belong to the selected squad.");
        }

        boolean isTargetActive = targetUser.getState() == null || targetUser.getState();
        if (!isTargetActive) {
            throw new AccessDeniedException("You can only log activities for members of squads you actively lead.");
        }

        if (currentUser.getRole() == Role.CHAPTER_LEADER) {
            boolean isLeaderOfSquad = squad.getChapterLead() != null && squad.getChapterLead().getId().equals(currentUser.getId());
            if (!isLeaderOfSquad) {
                throw new AccessDeniedException("You can only log activities for members of squads you actively lead.");
            }
            if (targetUser.getRole() != Role.DEVELOPER) {
                throw new AccessDeniedException("Chapter Leaders cannot log activities for other Chapter Leaders, Team Leaders, or Super Admins.");
            }
            return;
        }

        if (currentUser.getRole() == Role.TEAM_LEADER) {
            if (targetUser.getRole() == Role.TEAM_LEADER || targetUser.getRole() == Role.SUPER_ADMIN) {
                throw new AccessDeniedException("Team Leaders cannot log activities for other Team Leaders or Super Admins.");
            }
            return;
        }

    }

    private void assertCanActOnActivity(Activity activity, User currentUser) {
        User developer = activity.getDeveloper();
        boolean isSelf = isCurrentUser(developer.getId(), currentUser);

        if (isSelf || isTeamLeader(currentUser)) {
            return;
        }

        boolean leadsActivitySquad = activity.getSquad() != null
                && activity.getSquad().getChapterLead() != null
                && activity.getSquad().getChapterLead().getId().equals(currentUser.getId());

        if (isChapterLeader(currentUser) && leadsActivitySquad) {
            return;
        }

        throw new AccessDeniedException("Security Alert: You can only modify or submit activities you're responsible for.");
    }

    private void updateSquad(Activity activity, ActivityDto requestDto, User currentUser) {
        if (requestDto.getSquadId() == null) {
            return;
        }

        Squad squad = findSquad(requestDto.getSquadId());
        if (!isTeamLeader(currentUser)) {
            boolean isLead = squad.getChapterLead() != null && squad.getChapterLead().getId().equals(currentUser.getId());
            if (!isLead && !isMemberOfSquad(currentUser, requestDto.getSquadId())) {
                throw new AccessDeniedException("Security Alert: You do not have access to this squad.");
            }
        }
        activity.setSquad(squad);
    }

    private void updateActivityType(Activity activity, ActivityDto requestDto) {
        if (requestDto.getActivityTypeId() == null) {
            return;
        }

        ActivityType activityType = findActivityType(requestDto.getActivityTypeId());
        activity.setActivityType(activityType);
        activity.setWeight(activityType.getWeight());
    }

    private void recalculatePoints(Activity activity) {
        BigDecimal duration = activity.getDuration();
        BigDecimal weight = activity.getWeight();

        if (duration != null && weight != null) {
            activity.setPoints(duration.multiply(weight));
        }
    }

    private List<ActivityDto> getAllPendingReviews() {
        return mapToDtoList(activityRepository.findByStatus(ActivityStatus.PENDING_REVIEW));
    }

    private List<ActivityDto> getChapterLeaderPendingReviews(User currentUser) {
        List<Long> squadIds = squadRepository.findByChapterLeadId(currentUser.getId()).stream()
                .map(Squad::getId)
                .toList();

        if (squadIds.isEmpty()) {
            return List.of();
        }

        return mapToDtoList(activityRepository.findBySquadIdInAndStatus(squadIds, ActivityStatus.PENDING_REVIEW));
    }

    private void validateCanSubmit(Activity activity) {
        if (activity.getStatus() != ActivityStatus.DRAFT && activity.getStatus() != ActivityStatus.REJECTED) {
            throw new IllegalStateException("Only DRAFT or REJECTED activities can be submitted for review");
        }
    }

    private void validateCanUpdate(Activity activity, User currentUser) {
        assertCanActOnActivity(activity, currentUser);

        if (activity.getStatus() == ActivityStatus.APPROVED || activity.getStatus() == ActivityStatus.MODIFIED_APPROVED) {
            throw new IllegalStateException("Approved activities cannot be modified");
        }
    }

    private void checkActivityOwnership(Activity activity, User currentUser) {
        if (!activity.getDeveloper().getId().equals(currentUser.getId())) {
            throw new AccessDeniedException("Security Alert: You can only modify or submit your own activities.");
        }
    }

    private void logActivity(Activity activity, String actionType, User user, String description) {
        ActivityLog log = new ActivityLog();
        log.setActivity(activity);
        log.setActionType(actionType);
        log.setPerformedBy(user.getName() != null ? user.getName() : user.getEmail());
        log.setDescription(description);
        log.setTimestamp(LocalDateTime.now());
        activityLogRepository.save(log);
    }

    private boolean isTeamLeader(User user) {
        return user.getRole() == Role.TEAM_LEADER || user.getRole() == Role.SUPER_ADMIN;
    }

    private boolean isChapterLeader(User user) {
        return user.getRole() == Role.CHAPTER_LEADER;
    }

    private boolean isCurrentUser(Long userId, User currentUser) {
        return currentUser.getId().equals(userId);
    }

    private boolean isMemberOfSquad(User user, Long squadId) {
        return user.getSquads().stream()
                .anyMatch(squad -> squad.getId().equals(squadId));
    }

    private Activity findActivity(Long id) {
        return activityRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Activity not found with id: " + id));
    }

    private User findUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }

    private Squad findSquad(Long id) {
        return squadRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Squad not found with id: " + id));
    }

    private ActivityType findActivityType(Long id) {
        return activityTypeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("ActivityType not found with id: " + id));
    }

    private List<ActivityDto> mapToDtoList(List<Activity> activities) {
        return activities.stream()
                .map(activityMapper::toDto)
                .toList();
    }

    private void validateActivityDate(LocalDate date) {
        if (date != null && date.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Activity date cannot be in the future");
        }
    }

    private void applyLeadershipAutoApproval(Activity activity, User currentUser) {
        activity.setStatus(ActivityStatus.APPROVED);
        ActivityReview autoReview = new ActivityReview();
        autoReview.setActivity(activity);
        autoReview.setAction(Action.APPROVED);
        autoReview.setReviewer(currentUser);
        autoReview.setReviewedAt(LocalDateTime.now());
        autoReview.setComment("Auto-approved (Leadership submission)");

        if (activity.getReviews() == null) {
            activity.setReviews(new ArrayList<>());
        }
        activity.getReviews().add(autoReview);
    }

    private void validateActivityFields(ActivityDto dto) {
        if (dto.getScope() == null || dto.getScope().trim().isEmpty()) {
            throw new IllegalArgumentException("Scope/Feature cannot be empty");
        }
        if (dto.getDescription() == null || dto.getDescription().trim().isEmpty()) {
            throw new IllegalArgumentException("Description cannot be empty");
        }
        if (dto.getDuration() == null || dto.getDuration().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Duration must be greater than zero");
        }
    }
}