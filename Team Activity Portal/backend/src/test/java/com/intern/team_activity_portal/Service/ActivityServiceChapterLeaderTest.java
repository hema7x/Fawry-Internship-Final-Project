package com.intern.team_activity_portal.Service;

import com.intern.team_activity_portal.Config.PaginationProperties;
import com.intern.team_activity_portal.Dto.ActivityDto;
import com.intern.team_activity_portal.Entity.Activity;
import com.intern.team_activity_portal.Entity.ActivityType;
import com.intern.team_activity_portal.Entity.Squad;
import com.intern.team_activity_portal.Entity.User;
import com.intern.team_activity_portal.Enum.Action;
import com.intern.team_activity_portal.Enum.ActivityStatus;
import com.intern.team_activity_portal.Enum.Role;
import com.intern.team_activity_portal.Mapper.*;
import com.intern.team_activity_portal.Repositories.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ActivityServiceChapterLeaderTest {

    @Mock
    private ActivityRepository activityRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private SquadRepository squadRepository;

    @Mock
    private ActivityTypeRepository activityTypeRepository;

    @Mock
    private ActivityMapper activityMapper;

    @Mock
    private ActivityReviewRepository activityReviewRepository;

    @Mock
    private ActivityReviewMapper activityReviewMapper;

    @Mock
    private PaginationProperties paginationProperties;

    @Mock
    private ActivityLogRepository activityLogRepository;

    @Mock
    private ActivityLogMapper activityLogMapper;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private ActivityService activityService;

    private User chapterLead;
    private User otherChapterLead;
    private User targetDeveloper;
    private Squad ledSquad;
    private Squad otherSquad;
    private ActivityType activityType;

    @BeforeEach
    void setUp() {
        chapterLead = new User();
        chapterLead.setId(10L);
        chapterLead.setName("Ahmed Lead");
        chapterLead.setRole(Role.CHAPTER_LEADER);
        chapterLead.setState(true);
        chapterLead.setSquads(new ArrayList<>());

        otherChapterLead = new User();
        otherChapterLead.setId(99L);
        otherChapterLead.setName("Other Lead");
        otherChapterLead.setRole(Role.CHAPTER_LEADER);
        otherChapterLead.setState(true);
        otherChapterLead.setSquads(new ArrayList<>());

        targetDeveloper = new User();
        targetDeveloper.setId(20L);
        targetDeveloper.setName("Samira");
        targetDeveloper.setRole(Role.DEVELOPER);
        targetDeveloper.setState(true);
        targetDeveloper.setSquads(new ArrayList<>());

        ledSquad = new Squad();
        ledSquad.setId(100L);
        ledSquad.setName("Led Squad");
        ledSquad.setChapterLead(chapterLead);
        ledSquad.setUsers(new ArrayList<>(List.of(chapterLead, targetDeveloper)));

        otherSquad = new Squad();
        otherSquad.setId(200L);
        otherSquad.setName("Other Squad");
        otherSquad.setChapterLead(otherChapterLead);
        otherSquad.setUsers(new ArrayList<>(List.of(otherChapterLead, chapterLead, targetDeveloper)));

        chapterLead.getSquads().add(ledSquad);
        chapterLead.getSquads().add(otherSquad);
        targetDeveloper.getSquads().add(ledSquad);
        targetDeveloper.getSquads().add(otherSquad);

        activityType = new ActivityType();
        activityType.setId(1L);
        activityType.setName("Development");
        activityType.setWeight(new BigDecimal("1.5"));
    }

    @Test
    void chapterLeader_canLogActivityForOther_whenActivelyLeadingSquad() {
        ActivityDto request = new ActivityDto();
        request.setDeveloperId(targetDeveloper.getId());
        request.setSquadId(ledSquad.getId());
        request.setActivityTypeId(activityType.getId());
        request.setDuration(new BigDecimal("4.0"));
        request.setScope("Valid Scope");
        request.setDescription("Valid Description");

        when(userRepository.findById(targetDeveloper.getId())).thenReturn(Optional.of(targetDeveloper));
        when(squadRepository.findById(ledSquad.getId())).thenReturn(Optional.of(ledSquad));
        when(activityTypeRepository.findById(activityType.getId())).thenReturn(Optional.of(activityType));

        Activity mockActivity = new Activity();
        mockActivity.setDuration(new BigDecimal("4.0"));
        mockActivity.setWeight(new BigDecimal("1.5"));
        when(activityMapper.toEntity(any(), any(), any(), any())).thenReturn(mockActivity);
        when(activityRepository.save(any())).thenReturn(mockActivity);
        when(activityMapper.toDto(any())).thenReturn(new ActivityDto());

        ActivityDto result = activityService.addActivity(request, chapterLead);
        assertNotNull(result);
        verify(activityRepository).save(any());
    }

    @Test
    void chapterLeader_cannotLogActivityForOther_whenNotActivelyLeadingSquad() {
        ActivityDto request = new ActivityDto();
        request.setDeveloperId(targetDeveloper.getId());
        request.setSquadId(otherSquad.getId());
        request.setActivityTypeId(activityType.getId());

        when(userRepository.findById(targetDeveloper.getId())).thenReturn(Optional.of(targetDeveloper));
        when(squadRepository.findById(otherSquad.getId())).thenReturn(Optional.of(otherSquad));

        AccessDeniedException ex = assertThrows(AccessDeniedException.class, () ->
                activityService.addActivity(request, chapterLead)
        );

        assertEquals("You can only log activities for members of squads you actively lead.", ex.getMessage());
        verify(activityRepository, never()).save(any());
    }

    @Test
    void chapterLeader_cannotLogActivityForInactiveMember() {
        targetDeveloper.setState(false);

        ActivityDto request = new ActivityDto();
        request.setDeveloperId(targetDeveloper.getId());
        request.setSquadId(ledSquad.getId());
        request.setActivityTypeId(activityType.getId());

        when(userRepository.findById(targetDeveloper.getId())).thenReturn(Optional.of(targetDeveloper));
        when(squadRepository.findById(ledSquad.getId())).thenReturn(Optional.of(ledSquad));

        AccessDeniedException ex = assertThrows(AccessDeniedException.class, () ->
                activityService.addActivity(request, chapterLead)
        );

        assertEquals("You can only log activities for members of squads you actively lead.", ex.getMessage());
    }

    @Test
    void chapterLeader_canLogActivityForMyself_inAnyAssignedSquad() {
        ActivityDto request = new ActivityDto();
        request.setDeveloperId(chapterLead.getId());
        request.setSquadId(otherSquad.getId());
        request.setActivityTypeId(activityType.getId());
        request.setDuration(new BigDecimal("2.0"));
        request.setScope("Valid Scope");
        request.setDescription("Valid Description");

        when(userRepository.findById(chapterLead.getId())).thenReturn(Optional.of(chapterLead));
        when(squadRepository.findById(otherSquad.getId())).thenReturn(Optional.of(otherSquad));
        when(activityTypeRepository.findById(activityType.getId())).thenReturn(Optional.of(activityType));

        Activity mockActivity = new Activity();
        mockActivity.setDuration(new BigDecimal("2.0"));
        mockActivity.setWeight(new BigDecimal("1.5"));
        when(activityMapper.toEntity(any(), any(), any(), any())).thenReturn(mockActivity);
        when(activityRepository.save(any())).thenReturn(mockActivity);
        when(activityMapper.toDto(any())).thenReturn(new ActivityDto());

        ActivityDto result = activityService.addActivity(request, chapterLead);
        assertNotNull(result);
        verify(activityRepository).save(any());
    }

    @Test
    void squadMapper_developerCount_shouldCountAllMembersExceptChapterLead() {
        SquadMapper mapper = new SquadMapperImpl();

        Squad squad = new Squad();
        squad.setId(1L);
        squad.setName("Core Squad");

        User lead = new User();
        lead.setId(5L);
        lead.setName("Lead");
        lead.setRole(Role.CHAPTER_LEADER);
        squad.setChapterLead(lead);

        User dev1 = new User();
        dev1.setId(10L);
        dev1.setRole(Role.DEVELOPER);

        User dev2 = new User();
        dev2.setId(20L);
        dev2.setRole(Role.DEVELOPER);

        User anotherCL = new User();
        anotherCL.setId(30L);
        anotherCL.setRole(Role.CHAPTER_LEADER);

        squad.setUsers(List.of(lead, dev1, dev2, anotherCL));

        var dto = mapper.toDto(squad);
        assertEquals(3, dto.getDeveloperCount(), "All members except the chapter lead must be counted");
    }

    @Test
    void addActivity_withExistingIdempotencyKey_returnsExistingWithoutSaving() {
        ActivityDto request = new ActivityDto();
        request.setIdempotencyKey("test-uuid-123");

        Activity existingActivity = new Activity();
        existingActivity.setId(50L);
        existingActivity.setIdempotencyKey("test-uuid-123");

        ActivityDto expectedDto = new ActivityDto();
        expectedDto.setId(50L);
        expectedDto.setIdempotencyKey("test-uuid-123");

        when(activityRepository.findByIdempotencyKey("test-uuid-123")).thenReturn(Optional.of(existingActivity));
        when(activityMapper.toDto(existingActivity)).thenReturn(expectedDto);

        ActivityDto result = activityService.addActivity(request, chapterLead);

        assertNotNull(result);
        assertEquals(50L, result.getId());
        assertEquals("test-uuid-123", result.getIdempotencyKey());
        verify(activityRepository, never()).save(any());
    }

    @Test
    void addActivity_withSubmitForReviewTrue_setsStatusPendingReview() {
        ActivityDto request = new ActivityDto();
        request.setDeveloperId(targetDeveloper.getId());
        request.setSquadId(ledSquad.getId());
        request.setActivityTypeId(activityType.getId());
        request.setDuration(new BigDecimal("2.0"));
        request.setScope("Valid Scope");
        request.setDescription("Valid Description");
        request.setSubmitForReview(true);
        request.setIdempotencyKey("new-key-1");

        when(userRepository.findById(targetDeveloper.getId())).thenReturn(Optional.of(targetDeveloper));
        when(squadRepository.findById(ledSquad.getId())).thenReturn(Optional.of(ledSquad));
        when(activityTypeRepository.findById(activityType.getId())).thenReturn(Optional.of(activityType));

        Activity mockActivity = new Activity();
        mockActivity.setDeveloper(targetDeveloper);
        mockActivity.setDuration(new BigDecimal("2.0"));
        mockActivity.setWeight(new BigDecimal("1.5"));
        when(activityMapper.toEntity(any(), any(), any(), any())).thenReturn(mockActivity);
        when(activityRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(activityMapper.toDto(any())).thenAnswer(invocation -> {
            Activity a = invocation.getArgument(0);
            ActivityDto dto = new ActivityDto();
            dto.setStatus(a.getStatus() != null ? a.getStatus().name() : null);
            dto.setIdempotencyKey(a.getIdempotencyKey());
            return dto;
        });

        ActivityDto result = activityService.addActivity(request, chapterLead);

        assertNotNull(result);
        assertEquals(ActivityStatus.PENDING_REVIEW.name(), result.getStatus());
        assertEquals(ActivityStatus.PENDING_REVIEW, mockActivity.getStatus());
        assertNotNull(mockActivity.getSubmittedDate());
        assertEquals("new-key-1", mockActivity.getIdempotencyKey());
        verify(activityRepository).save(mockActivity);
    }

    @Test
    void addActivity_withSubmitForReviewFalse_setsStatusDraft() {
        ActivityDto request = new ActivityDto();
        request.setDeveloperId(targetDeveloper.getId());
        request.setSquadId(ledSquad.getId());
        request.setActivityTypeId(activityType.getId());
        request.setDuration(new BigDecimal("2.0"));
        request.setScope("Valid Scope");
        request.setDescription("Valid Description");
        request.setSubmitForReview(false);
        request.setIdempotencyKey("new-key-2");

        when(userRepository.findById(targetDeveloper.getId())).thenReturn(Optional.of(targetDeveloper));
        when(squadRepository.findById(ledSquad.getId())).thenReturn(Optional.of(ledSquad));
        when(activityTypeRepository.findById(activityType.getId())).thenReturn(Optional.of(activityType));

        Activity mockActivity = new Activity();
        mockActivity.setDuration(new BigDecimal("2.0"));
        mockActivity.setWeight(new BigDecimal("1.5"));
        when(activityMapper.toEntity(any(), any(), any(), any())).thenReturn(mockActivity);
        when(activityRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(activityMapper.toDto(any())).thenAnswer(invocation -> {
            Activity a = invocation.getArgument(0);
            ActivityDto dto = new ActivityDto();
            dto.setStatus(a.getStatus() != null ? a.getStatus().name() : null);
            return dto;
        });

        ActivityDto result = activityService.addActivity(request, chapterLead);

        assertNotNull(result);
        assertEquals(ActivityStatus.DRAFT.name(), result.getStatus());
        assertEquals(ActivityStatus.DRAFT, mockActivity.getStatus());
        assertNull(mockActivity.getSubmittedDate());
        assertEquals("new-key-2", mockActivity.getIdempotencyKey());
        verify(activityRepository).save(mockActivity);
    }

    @Test
    void addActivity_withFutureDate_throwsIllegalArgumentException() {
        ActivityDto request = new ActivityDto();
        request.setDeveloperId(targetDeveloper.getId());
        request.setSquadId(ledSquad.getId());
        request.setActivityTypeId(activityType.getId());
        request.setDuration(new BigDecimal("2.0"));
        request.setDate(LocalDate.now().plusDays(1));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                activityService.addActivity(request, chapterLead)
        );

        assertEquals("Activity date cannot be in the future", ex.getMessage());
        verify(activityRepository, never()).save(any());
    }

    @Test
    void updateActivity_withFutureDate_throwsIllegalArgumentException() {
        Activity activity = new Activity();
        activity.setId(99L);
        activity.setDeveloper(targetDeveloper);
        activity.setStatus(ActivityStatus.DRAFT);
        when(activityRepository.findById(99L)).thenReturn(Optional.of(activity));

        ActivityDto request = new ActivityDto();
        request.setDate(LocalDate.now().plusDays(5));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                activityService.updateActivity(99L, request, targetDeveloper)
        );

        assertEquals("Activity date cannot be in the future", ex.getMessage());
        verify(activityRepository, never()).save(activity);
    }

    @Test
    void addActivity_withSubmitForReviewTrue_byTeamLeader_autoApprovesActivity() {
        User teamLeader = new User();
        teamLeader.setId(5L);
        teamLeader.setName("Tarek TL");
        teamLeader.setRole(Role.TEAM_LEADER);

        ActivityDto request = new ActivityDto();
        request.setDeveloperId(targetDeveloper.getId());
        request.setSquadId(ledSquad.getId());
        request.setActivityTypeId(activityType.getId());
        request.setDuration(new BigDecimal("3.0"));
        request.setScope("Valid Scope");
        request.setDescription("Valid Description");
        request.setSubmitForReview(true);

        when(userRepository.findById(targetDeveloper.getId())).thenReturn(Optional.of(targetDeveloper));
        when(squadRepository.findById(ledSquad.getId())).thenReturn(Optional.of(ledSquad));
        when(activityTypeRepository.findById(activityType.getId())).thenReturn(Optional.of(activityType));

        Activity mockActivity = new Activity();
        mockActivity.setDuration(new BigDecimal("3.0"));
        mockActivity.setWeight(new BigDecimal("1.5"));
        mockActivity.setReviews(new ArrayList<>());
        when(activityMapper.toEntity(any(), any(), any(), any())).thenReturn(mockActivity);
        when(activityRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(activityMapper.toDto(any())).thenAnswer(invocation -> {
            Activity a = invocation.getArgument(0);
            ActivityDto dto = new ActivityDto();
            dto.setStatus(a.getStatus() != null ? a.getStatus().name() : null);
            return dto;
        });

        ActivityDto result = activityService.addActivity(request, teamLeader);

        assertNotNull(result);
        assertEquals(ActivityStatus.APPROVED.name(), result.getStatus());
        assertEquals(ActivityStatus.APPROVED, mockActivity.getStatus());
        assertNotNull(mockActivity.getSubmittedDate());
        assertEquals(1, mockActivity.getReviews().size());
        assertEquals(Action.APPROVED, mockActivity.getReviews().get(0).getAction());
        assertEquals(teamLeader, mockActivity.getReviews().get(0).getReviewer());
        assertEquals("Auto-approved (Leadership submission)", mockActivity.getReviews().get(0).getComment());
        verify(activityRepository).save(mockActivity);
    }

    @Test
    void submitActivity_bySuperAdmin_autoApprovesDraftActivity() {
        User superAdmin = new User();
        superAdmin.setId(1L);
        superAdmin.setName("Super Admin");
        superAdmin.setRole(Role.SUPER_ADMIN);

        Activity draftActivity = new Activity();
        draftActivity.setId(55L);
        draftActivity.setDeveloper(targetDeveloper);
        draftActivity.setStatus(ActivityStatus.DRAFT);
        draftActivity.setReviews(new ArrayList<>());

        when(activityRepository.findById(55L)).thenReturn(Optional.of(draftActivity));
        when(activityRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(activityMapper.toDto(any())).thenAnswer(invocation -> {
            Activity a = invocation.getArgument(0);
            ActivityDto dto = new ActivityDto();
            dto.setStatus(a.getStatus() != null ? a.getStatus().name() : null);
            return dto;
        });

        ActivityDto result = activityService.submitActivity(55L, superAdmin);

        assertNotNull(result);
        assertEquals(ActivityStatus.APPROVED.name(), result.getStatus());
        assertEquals(ActivityStatus.APPROVED, draftActivity.getStatus());
        assertNotNull(draftActivity.getSubmittedDate());
        assertEquals(1, draftActivity.getReviews().size());
        assertEquals(Action.APPROVED, draftActivity.getReviews().get(0).getAction());
        assertEquals(superAdmin, draftActivity.getReviews().get(0).getReviewer());
        verify(activityRepository).save(draftActivity);
    }

    @Test
    void developer_cannotLogActivityForOther() {
        User devCaller = new User();
        devCaller.setId(50L);
        devCaller.setRole(Role.DEVELOPER);

        ActivityDto request = new ActivityDto();
        request.setDeveloperId(targetDeveloper.getId());
        request.setSquadId(ledSquad.getId());

        when(userRepository.findById(targetDeveloper.getId())).thenReturn(Optional.of(targetDeveloper));
        when(squadRepository.findById(ledSquad.getId())).thenReturn(Optional.of(ledSquad));

        AccessDeniedException ex = assertThrows(AccessDeniedException.class, () ->
                activityService.addActivity(request, devCaller)
        );
        assertEquals("Security Alert: You can only log activities for yourself!", ex.getMessage());
    }

    @Test
    void chapterLeader_cannotLogActivityForAnotherChapterLeader() {
        User anotherLeader = new User();
        anotherLeader.setId(77L);
        anotherLeader.setRole(Role.CHAPTER_LEADER);
        anotherLeader.setState(true);
        anotherLeader.setSquads(List.of(ledSquad));
        ledSquad.getUsers().add(anotherLeader);

        ActivityDto request = new ActivityDto();
        request.setDeveloperId(anotherLeader.getId());
        request.setSquadId(ledSquad.getId());

        when(userRepository.findById(anotherLeader.getId())).thenReturn(Optional.of(anotherLeader));
        when(squadRepository.findById(ledSquad.getId())).thenReturn(Optional.of(ledSquad));

        AccessDeniedException ex = assertThrows(AccessDeniedException.class, () ->
                activityService.addActivity(request, chapterLead)
        );
        assertEquals("Chapter Leaders cannot log activities for other Chapter Leaders, Team Leaders, or Super Admins.", ex.getMessage());
    }

    @Test
    void chapterLeader_cannotLogActivityForTeamLeader() {
        User teamLeader = new User();
        teamLeader.setId(88L);
        teamLeader.setRole(Role.TEAM_LEADER);
        teamLeader.setState(true);
        teamLeader.setSquads(List.of(ledSquad));
        ledSquad.getUsers().add(teamLeader);

        ActivityDto request = new ActivityDto();
        request.setDeveloperId(teamLeader.getId());
        request.setSquadId(ledSquad.getId());

        when(userRepository.findById(teamLeader.getId())).thenReturn(Optional.of(teamLeader));
        when(squadRepository.findById(ledSquad.getId())).thenReturn(Optional.of(ledSquad));

        AccessDeniedException ex = assertThrows(AccessDeniedException.class, () ->
                activityService.addActivity(request, chapterLead)
        );
        assertEquals("Chapter Leaders cannot log activities for other Chapter Leaders, Team Leaders, or Super Admins.", ex.getMessage());
    }

    @Test
    void teamLeader_cannotLogActivityForAnotherTeamLeader() {
        User tlCaller = new User();
        tlCaller.setId(5L);
        tlCaller.setRole(Role.TEAM_LEADER);

        User anotherTl = new User();
        anotherTl.setId(6L);
        anotherTl.setRole(Role.TEAM_LEADER);
        anotherTl.setState(true);
        anotherTl.setSquads(List.of(ledSquad));
        ledSquad.getUsers().add(anotherTl);

        ActivityDto request = new ActivityDto();
        request.setDeveloperId(anotherTl.getId());
        request.setSquadId(ledSquad.getId());

        when(userRepository.findById(anotherTl.getId())).thenReturn(Optional.of(anotherTl));
        when(squadRepository.findById(ledSquad.getId())).thenReturn(Optional.of(ledSquad));

        AccessDeniedException ex = assertThrows(AccessDeniedException.class, () ->
                activityService.addActivity(request, tlCaller)
        );
        assertEquals("Team Leaders cannot log activities for other Team Leaders or Super Admins.", ex.getMessage());
    }

    @Test
    void teamLeader_cannotLogActivityForSuperAdmin() {
        User tlCaller = new User();
        tlCaller.setId(5L);
        tlCaller.setRole(Role.TEAM_LEADER);

        User superAdmin = new User();
        superAdmin.setId(1L);
        superAdmin.setRole(Role.SUPER_ADMIN);
        superAdmin.setState(true);
        superAdmin.setSquads(List.of(ledSquad));
        ledSquad.getUsers().add(superAdmin);

        ActivityDto request = new ActivityDto();
        request.setDeveloperId(superAdmin.getId());
        request.setSquadId(ledSquad.getId());

        when(userRepository.findById(superAdmin.getId())).thenReturn(Optional.of(superAdmin));
        when(squadRepository.findById(ledSquad.getId())).thenReturn(Optional.of(ledSquad));

        AccessDeniedException ex = assertThrows(AccessDeniedException.class, () ->
                activityService.addActivity(request, tlCaller)
        );
        assertEquals("Team Leaders cannot log activities for other Team Leaders or Super Admins.", ex.getMessage());
    }

    @Test
    void teamLeader_cannotLogActivityForMemberNotInSquad() {
        User tlCaller = new User();
        tlCaller.setId(5L);
        tlCaller.setRole(Role.TEAM_LEADER);

        User outsideDev = new User();
        outsideDev.setId(90L);
        outsideDev.setRole(Role.DEVELOPER);
        outsideDev.setState(true);
        outsideDev.setSquads(new ArrayList<>()); // Not in ledSquad

        ActivityDto request = new ActivityDto();
        request.setDeveloperId(outsideDev.getId());
        request.setSquadId(ledSquad.getId());

        when(userRepository.findById(outsideDev.getId())).thenReturn(Optional.of(outsideDev));
        when(squadRepository.findById(ledSquad.getId())).thenReturn(Optional.of(ledSquad));

        AccessDeniedException ex = assertThrows(AccessDeniedException.class, () ->
                activityService.addActivity(request, tlCaller)
        );
        assertEquals("The target member does not belong to the selected squad.", ex.getMessage());
    }

    @Test
    void updateActivity_whenPendingReview_byAuthorizedLeader_succeeds() {
        Activity activity = new Activity();
        activity.setId(84L);
        activity.setDeveloper(targetDeveloper);
        activity.setSquad(ledSquad);
        activity.setStatus(ActivityStatus.PENDING_REVIEW);
        activity.setDuration(new BigDecimal("2.0"));
        activity.setWeight(new BigDecimal("1.5"));
        when(activityRepository.findById(84L)).thenReturn(Optional.of(activity));
        when(activityRepository.save(any(Activity.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(activityMapper.toDto(any(Activity.class))).thenAnswer(invocation -> {
            Activity a = invocation.getArgument(0);
            ActivityDto dto = new ActivityDto();
            dto.setId(a.getId());
            dto.setStatus(a.getStatus() != null ? a.getStatus().name() : null);
            dto.setDuration(a.getDuration());
            dto.setPoints(a.getPoints());
            return dto;
        });

        ActivityDto request = new ActivityDto();
        request.setDate(LocalDate.now());
        request.setDuration(new BigDecimal("4.0"));
        request.setScope("Valid Scope");
        request.setDescription("Valid Description");

        ActivityDto result = activityService.updateActivity(84L, request, chapterLead);

        assertNotNull(result);
        assertEquals("PENDING_REVIEW", result.getStatus());
        verify(activityRepository).save(activity);
    }

    @Test
    void updateActivity_whenPendingReview_byDeveloper_succeeds() {
        Activity activity = new Activity();
        activity.setId(84L);
        activity.setDeveloper(targetDeveloper);
        activity.setSquad(ledSquad);
        activity.setStatus(ActivityStatus.PENDING_REVIEW);
        activity.setDuration(new BigDecimal("2.0"));
        activity.setWeight(new BigDecimal("1.5"));
        when(activityRepository.findById(84L)).thenReturn(Optional.of(activity));
        when(activityRepository.save(any(Activity.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(activityMapper.toDto(any(Activity.class))).thenAnswer(invocation -> {
            Activity a = invocation.getArgument(0);
            ActivityDto dto = new ActivityDto();
            dto.setId(a.getId());
            dto.setStatus(a.getStatus() != null ? a.getStatus().name() : null);
            dto.setDuration(a.getDuration());
            dto.setPoints(a.getPoints());
            return dto;
        });

        ActivityDto request = new ActivityDto();
        request.setDate(LocalDate.now());
        request.setDuration(new BigDecimal("3.5"));
        request.setScope("Valid Scope");
        request.setDescription("Valid Description");

        ActivityDto result = activityService.updateActivity(84L, request, targetDeveloper);

        assertNotNull(result);
        assertEquals("PENDING_REVIEW", result.getStatus());
        verify(activityRepository).save(activity);
    }

    @Test
    void updateActivity_whenApproved_throwsIllegalStateException() {
        Activity activity = new Activity();
        activity.setId(85L);
        activity.setDeveloper(targetDeveloper);
        activity.setSquad(ledSquad);
        activity.setStatus(ActivityStatus.APPROVED);
        when(activityRepository.findById(85L)).thenReturn(Optional.of(activity));

        ActivityDto request = new ActivityDto();
        request.setDate(LocalDate.now());

        IllegalStateException ex = assertThrows(IllegalStateException.class, () ->
                activityService.updateActivity(85L, request, targetDeveloper)
        );
        assertEquals("Approved activities cannot be modified", ex.getMessage());
        verify(activityRepository, never()).save(any());
    }

    @Test
    void updateActivity_whenStatusIsModifiedApproved_throwsIllegalStateException() {
        Activity activity = new Activity();
        activity.setId(87L);
        activity.setDeveloper(targetDeveloper);
        activity.setSquad(ledSquad);
        activity.setStatus(ActivityStatus.MODIFIED_APPROVED);
        when(activityRepository.findById(87L)).thenReturn(Optional.of(activity));

        ActivityDto request = new ActivityDto();
        request.setDate(LocalDate.now());

        IllegalStateException ex = assertThrows(IllegalStateException.class, () ->
                activityService.updateActivity(87L, request, targetDeveloper)
        );
        assertEquals("Approved activities cannot be modified", ex.getMessage());
        verify(activityRepository, never()).save(any());
    }

    @Test
    void addActivity_withBlankScope_throwsIllegalArgumentException() {
        ActivityDto request = new ActivityDto();
        request.setDeveloperId(targetDeveloper.getId());
        request.setSquadId(ledSquad.getId());
        request.setActivityTypeId(activityType.getId());
        request.setDuration(new BigDecimal("2.0"));
        request.setScope("   ");
        request.setDescription("Valid Description");

        when(userRepository.findById(targetDeveloper.getId())).thenReturn(Optional.of(targetDeveloper));
        when(squadRepository.findById(ledSquad.getId())).thenReturn(Optional.of(ledSquad));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                activityService.addActivity(request, chapterLead)
        );
        assertEquals("Scope/Feature cannot be empty", ex.getMessage());
    }

    @Test
    void addActivity_withBlankDescription_throwsIllegalArgumentException() {
        ActivityDto request = new ActivityDto();
        request.setDeveloperId(targetDeveloper.getId());
        request.setSquadId(ledSquad.getId());
        request.setActivityTypeId(activityType.getId());
        request.setDuration(new BigDecimal("2.0"));
        request.setScope("Valid Scope");
        request.setDescription("   ");

        when(userRepository.findById(targetDeveloper.getId())).thenReturn(Optional.of(targetDeveloper));
        when(squadRepository.findById(ledSquad.getId())).thenReturn(Optional.of(ledSquad));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                activityService.addActivity(request, chapterLead)
        );
        assertEquals("Description cannot be empty", ex.getMessage());
    }

    @Test
    void addActivity_withZeroOrNegativeDuration_throwsIllegalArgumentException() {
        ActivityDto request = new ActivityDto();
        request.setDeveloperId(targetDeveloper.getId());
        request.setSquadId(ledSquad.getId());
        request.setActivityTypeId(activityType.getId());
        request.setDuration(BigDecimal.ZERO);
        request.setScope("Valid Scope");
        request.setDescription("Valid Description");

        when(userRepository.findById(targetDeveloper.getId())).thenReturn(Optional.of(targetDeveloper));
        when(squadRepository.findById(ledSquad.getId())).thenReturn(Optional.of(ledSquad));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                activityService.addActivity(request, chapterLead)
        );
        assertEquals("Duration must be greater than zero", ex.getMessage());
    }

    @Test
    void updateActivity_withBlankScope_throwsIllegalArgumentException() {
        Activity activity = new Activity();
        activity.setId(86L);
        activity.setDeveloper(targetDeveloper);
        activity.setSquad(ledSquad);
        activity.setStatus(ActivityStatus.DRAFT);
        when(activityRepository.findById(86L)).thenReturn(Optional.of(activity));

        ActivityDto request = new ActivityDto();
        request.setDate(LocalDate.now());
        request.setScope("");
        request.setDescription("Valid Description");
        request.setDuration(new BigDecimal("1.0"));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                activityService.updateActivity(86L, request, targetDeveloper)
        );
        assertEquals("Scope/Feature cannot be empty", ex.getMessage());
    }

    @Test
    void updateActivity_withBlankDescription_throwsIllegalArgumentException() {
        Activity activity = new Activity();
        activity.setId(86L);
        activity.setDeveloper(targetDeveloper);
        activity.setSquad(ledSquad);
        activity.setStatus(ActivityStatus.DRAFT);
        when(activityRepository.findById(86L)).thenReturn(Optional.of(activity));

        ActivityDto request = new ActivityDto();
        request.setDate(LocalDate.now());
        request.setScope("Valid Scope");
        request.setDescription("  ");
        request.setDuration(new BigDecimal("1.0"));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                activityService.updateActivity(86L, request, targetDeveloper)
        );
        assertEquals("Description cannot be empty", ex.getMessage());
    }

    @Test
    void updateActivity_withZeroOrNegativeDuration_throwsIllegalArgumentException() {
        Activity activity = new Activity();
        activity.setId(86L);
        activity.setDeveloper(targetDeveloper);
        activity.setSquad(ledSquad);
        activity.setStatus(ActivityStatus.DRAFT);
        when(activityRepository.findById(86L)).thenReturn(Optional.of(activity));

        ActivityDto request = new ActivityDto();
        request.setDate(LocalDate.now());
        request.setScope("Valid Scope");
        request.setDescription("Valid Description");
        request.setDuration(new BigDecimal("-1.0"));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                activityService.updateActivity(86L, request, targetDeveloper)
        );
        assertEquals("Duration must be greater than zero", ex.getMessage());
    }

    @Test
    void deleteActivity_draft_removesLogsBeforeActivity() {
        Activity draft = new Activity();
        draft.setId(1L);
        draft.setDeveloper(targetDeveloper);
        draft.setStatus(ActivityStatus.DRAFT);
        when(activityRepository.findById(1L)).thenReturn(Optional.of(draft));

        activityService.deleteActivity(1L, targetDeveloper);

        var order = inOrder(activityLogRepository, activityRepository);
        order.verify(activityLogRepository).deleteByActivityId(1L);
        order.verify(activityRepository).delete(draft);
        verify(activityLogRepository, never()).save(any());
    }

    @Test
    void deleteActivity_notDraft_isRejectedAndKeepsLogs() {
        Activity approved = new Activity();
        approved.setId(1L);
        approved.setDeveloper(targetDeveloper);
        approved.setStatus(ActivityStatus.APPROVED);
        when(activityRepository.findById(1L)).thenReturn(Optional.of(approved));

        assertThrows(IllegalStateException.class, () -> activityService.deleteActivity(1L, targetDeveloper));

        verify(activityLogRepository, never()).deleteByActivityId(any());
        verify(activityRepository, never()).delete(any());
    }
}
