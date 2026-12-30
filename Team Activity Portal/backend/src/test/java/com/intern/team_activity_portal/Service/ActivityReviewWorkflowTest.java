package com.intern.team_activity_portal.Service;

import com.intern.team_activity_portal.Dto.ActivityReviewDto;
import com.intern.team_activity_portal.Entity.*;
import com.intern.team_activity_portal.Enum.Action;
import com.intern.team_activity_portal.Enum.ActivityStatus;
import com.intern.team_activity_portal.Enum.Role;
import com.intern.team_activity_portal.Mapper.ActivityLogMapper;
import com.intern.team_activity_portal.Mapper.ActivityReviewMapper;
import com.intern.team_activity_portal.Repositories.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ActivityReviewWorkflowTest {

    @Mock
    private ActivityReviewRepository activityReviewRepository;

    @Mock
    private ActivityRepository activityRepository;

    @Mock
    private ActivityReviewMapper activityReviewMapper;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ActivityLogRepository activityLogRepository;

    @Mock
    private ActivityLogMapper activityLogMapper;

    @Mock
    private ActivityTypeRepository activityTypeRepository;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private ActivityReviewService activityReviewService;

    private User reviewer;
    private User developer;
    private Squad squad;
    private Activity activity;
    private ActivityType originalType;
    private ActivityType newType;

    @BeforeEach
    void setUp() {
        reviewer = new User();
        reviewer.setId(10L);
        reviewer.setEmail("lead@portal.com");
        reviewer.setName("Chapter Lead");
        reviewer.setRole(Role.CHAPTER_LEADER);

        squad = new Squad();
        squad.setId(1L);
        squad.setName("Core Squad");
        squad.setChapterLead(reviewer);

        reviewer.setSquads(List.of(squad));

        developer = new User();
        developer.setId(20L);
        developer.setEmail("dev@portal.com");
        developer.setName("Developer One");
        developer.setRole(Role.DEVELOPER);
        developer.setSquads(List.of(squad));

        originalType = new ActivityType();
        originalType.setId(100L);
        originalType.setName("Development");
        originalType.setWeight(new BigDecimal("1.5"));

        newType = new ActivityType();
        newType.setId(200L);
        newType.setName("Architecture Review");
        newType.setWeight(new BigDecimal("2.0"));

        activity = new Activity();
        activity.setId(50L);
        activity.setDeveloper(developer);
        activity.setSquad(squad);
        activity.setActivityType(originalType);
        activity.setWeight(originalType.getWeight());
        activity.setDuration(new BigDecimal("4.0"));
        activity.setPoints(new BigDecimal("6.0"));
        activity.setScope("Feature Alpha");
        activity.setStatus(ActivityStatus.PENDING_REVIEW);
    }

    @Test
    void createReview_withModifiedApproved_updatesDurationTypeScopeAndResolvesStatus() {
        when(userRepository.findByEmail(reviewer.getEmail())).thenReturn(Optional.of(reviewer));
        when(activityRepository.findById(50L)).thenReturn(Optional.of(activity));
        when(activityTypeRepository.findById(200L)).thenReturn(Optional.of(newType));

        ActivityReview mockReview = new ActivityReview();
        mockReview.setId(1L);
        when(activityReviewMapper.toEntity(any(), any(), any())).thenReturn(mockReview);
        when(activityReviewRepository.save(any(ActivityReview.class))).thenReturn(mockReview);

        ActivityReviewDto resultDto = new ActivityReviewDto();
        resultDto.setId(1L);
        resultDto.setAction(Action.MODIFIED_APPROVED);
        when(activityReviewMapper.toDto(mockReview)).thenReturn(resultDto);

        ActivityReviewDto request = new ActivityReviewDto();
        LocalDate updatedDate = LocalDate.now().minusDays(1);
        request.setActivityId(50L);
        request.setReviewerId(reviewer.getId());
        request.setAction(Action.MODIFIED_APPROVED);
        request.setModifiedDuration(new BigDecimal("5.0"));
        request.setActivityTypeId(200L);
        request.setScope("Feature Alpha Refined");
        request.setDescription("Refined description by lead");
        request.setUserStoryUrl("https://jira.example.com/STORY-123");
        request.setDate(updatedDate);
        request.setComment("Approved with updated hours and type");

        ActivityReviewDto actual = activityReviewService.createReview(request, reviewer.getEmail());

        assertNotNull(actual);
        assertEquals(Action.MODIFIED_APPROVED, actual.getAction());
        assertEquals(ActivityStatus.MODIFIED_APPROVED, activity.getStatus());
        assertEquals(new BigDecimal("5.0"), activity.getDuration());
        assertEquals(newType, activity.getActivityType());
        assertEquals(new BigDecimal("2.0"), activity.getWeight());
        assertEquals(0, new BigDecimal("10.0").compareTo(activity.getPoints()));
        assertEquals("Feature Alpha Refined", activity.getScope());
        assertEquals("Refined description by lead", activity.getDescription());
        assertEquals("https://jira.example.com/STORY-123", activity.getUserStoryUrl());
        assertEquals(updatedDate, activity.getDate());

        verify(activityRepository).save(activity);
        verify(activityLogRepository, times(1)).save(any(ActivityLog.class));
    }

    @Test
    void createReview_withModified_setsStatusDraftAndRequiresComment() {
        when(userRepository.findByEmail(reviewer.getEmail())).thenReturn(Optional.of(reviewer));
        when(activityRepository.findById(50L)).thenReturn(Optional.of(activity));

        ActivityReviewDto requestWithoutComment = new ActivityReviewDto();
        requestWithoutComment.setActivityId(50L);
        requestWithoutComment.setReviewerId(reviewer.getId());
        requestWithoutComment.setAction(Action.MODIFIED);
        requestWithoutComment.setComment("  ");

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                activityReviewService.createReview(requestWithoutComment, reviewer.getEmail())
        );
        assertEquals("A comment is required for rejection or modification.", ex.getMessage());

        ActivityReview mockReview = new ActivityReview();
        when(activityReviewMapper.toEntity(any(), any(), any())).thenReturn(mockReview);
        when(activityReviewRepository.save(any())).thenReturn(mockReview);
        when(activityReviewMapper.toDto(any())).thenReturn(new ActivityReviewDto());

        ActivityReviewDto requestWithComment = new ActivityReviewDto();
        requestWithComment.setActivityId(50L);
        requestWithComment.setReviewerId(reviewer.getId());
        requestWithComment.setAction(Action.MODIFIED);
        requestWithComment.setComment("Please adjust the scope description");

        activityReviewService.createReview(requestWithComment, reviewer.getEmail());

        assertEquals(ActivityStatus.DRAFT, activity.getStatus());
    }

    @Test
    void createReview_whenNotPendingReview_throwsIllegalStateException() {
        activity.setStatus(ActivityStatus.APPROVED);
        when(userRepository.findByEmail(reviewer.getEmail())).thenReturn(Optional.of(reviewer));
        when(activityRepository.findById(50L)).thenReturn(Optional.of(activity));

        ActivityReviewDto request = new ActivityReviewDto();
        request.setActivityId(50L);
        request.setReviewerId(reviewer.getId());
        request.setAction(Action.APPROVED);

        IllegalStateException ex = assertThrows(IllegalStateException.class, () ->
                activityReviewService.createReview(request, reviewer.getEmail())
        );
        assertEquals("Only activities pending review can be reviewed", ex.getMessage());
    }

    @Test
    void createReview_withNegativeDuration_throwsIllegalArgumentException() {
        when(userRepository.findByEmail(reviewer.getEmail())).thenReturn(Optional.of(reviewer));
        when(activityRepository.findById(50L)).thenReturn(Optional.of(activity));

        ActivityReviewDto request = new ActivityReviewDto();
        request.setActivityId(50L);
        request.setReviewerId(reviewer.getId());
        request.setAction(Action.MODIFIED_APPROVED);
        request.setModifiedDuration(new BigDecimal("-2.0"));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                activityReviewService.createReview(request, reviewer.getEmail())
        );
        assertEquals("Modified duration must be positive", ex.getMessage());
    }
}
