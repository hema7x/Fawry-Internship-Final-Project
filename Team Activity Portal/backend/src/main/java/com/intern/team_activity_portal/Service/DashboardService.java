package com.intern.team_activity_portal.Service;

import com.intern.team_activity_portal.Dto.ActivityDto;
import com.intern.team_activity_portal.Dto.DashboardDto;
import com.intern.team_activity_portal.Entity.Squad;
import com.intern.team_activity_portal.Entity.User;
import com.intern.team_activity_portal.Enum.ActivityStatus;
import com.intern.team_activity_portal.Enum.Role;
import com.intern.team_activity_portal.Exception.ResourceNotFoundException;
import com.intern.team_activity_portal.Mapper.ActivityMapper;
import com.intern.team_activity_portal.Repositories.ActivityRepository;
import com.intern.team_activity_portal.Repositories.SquadRepository;
import com.intern.team_activity_portal.Repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.time.temporal.WeekFields;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardService {

    private static final List<ActivityStatus> APPROVED_STATUSES = List.of(
            ActivityStatus.APPROVED,
            ActivityStatus.MODIFIED_APPROVED
    );

    private static final List<ActivityStatus> REVIEWED_STATUSES = List.of(
            ActivityStatus.APPROVED,
            ActivityStatus.MODIFIED_APPROVED,
            ActivityStatus.REJECTED
    );

    private final ActivityRepository activityRepository;
    private final UserRepository userRepository;
    private final SquadRepository squadRepository;
    private final ActivityMapper activityMapper;

    public DashboardDto getDeveloperDashboard(Long developerId) {
        assertDeveloperExists(developerId);

        DashboardDto dto = new DashboardDto();
        dto.setThisWeekHours(defaultDouble(sumThisWeekHours(developerId)));
        dto.setMonthlyApprovedPoints(defaultDouble(sumMonthlyApprovedPoints(developerId)));
        dto.setPendingReviewCount(defaultLong(countPendingReview(developerId)));
        dto.setRejectedThisMonthCount(defaultLong(countRejectedThisMonth(developerId)));
        dto.setRecentActivities(findRecentActivities(developerId));
        dto.setStatusSummary(buildDeveloperStatusSummary(developerId));

        return dto;
    }

    public DashboardDto getChapterLeaderDashboard(User chapterLeader) {
        List<Long> squadIds = extractSquadIds(chapterLeader);

        if (squadIds.isEmpty()) {
            return emptyChapterLeaderDashboard();
        }

        LocalDate[] range = monthToDateRange();

        DashboardDto dto = new DashboardDto();
        dto.setPendingReviewCount(defaultLong(
                activityRepository.countBySquadIdInAndStatusIn(squadIds, List.of(ActivityStatus.PENDING_REVIEW))
        ));
        dto.setTeamPointsThisMonth(defaultDouble(
                activityRepository.sumPointsBySquadIdInAndStatusInAndDateRange(squadIds, APPROVED_STATUSES, range[0], range[1])
        ));
        dto.setActiveDevelopersCount(defaultLong(
                userRepository.countBySquadsIdInAndRoleAndStateTrue(squadIds, Role.DEVELOPER)
        ));
        dto.setReviewedThisMonthCount(defaultLong(
                activityRepository.countReviewedBySquadIdInAndDateRange(squadIds, REVIEWED_STATUSES, range[0], range[1])
        ));
        dto.setPendingReviewActivities(findPendingReviewActivities(squadIds));
        dto.setPointsBySquad(mapPointsResults(
                activityRepository.findPointsBySquadIdInAndStatusInAndDateRange(squadIds, APPROVED_STATUSES, range[0], range[1])
        ));

        return dto;
    }

    public DashboardDto getTeamLeaderDashboard() {
        LocalDate[] range = monthToDateRange();

        DashboardDto dto = new DashboardDto();
        dto.setPendingReviewCount(defaultLong(activityRepository.countByStatus(ActivityStatus.PENDING_REVIEW)));
        dto.setTeamPointsThisMonth(defaultDouble(
                activityRepository.sumPointsByStatusInAndDateRange(APPROVED_STATUSES, range[0], range[1])
        ));
        dto.setActiveDevelopersCount(defaultLong(userRepository.countByRoleAndStateTrue(Role.DEVELOPER)));
        dto.setActivitiesLoggedThisMonthCount(defaultLong(activityRepository.countByDateBetween(range[0], range[1])));
        dto.setPendingReviewActivities(findAllPendingReviewActivities());
        dto.setPointsBySquad(mapPointsResults(
                activityRepository.findPointsBySquadAndStatusInAndDateRange(APPROVED_STATUSES, range[0], range[1])
        ));
        dto.setWeeklyPointsTrend(buildWeeklyPointsTrend());

        return dto;
    }

    private void assertDeveloperExists(Long developerId) {
        if (!userRepository.existsById(developerId)) {
            throw new ResourceNotFoundException("Developer not found with id: " + developerId);
        }
    }

    private Double sumThisWeekHours(Long developerId) {
        LocalDate[] range = weekToDateRange();
        return activityRepository.sumDurationByDeveloperIdAndDateRange(developerId, range[0], range[1]);
    }

    private Double sumMonthlyApprovedPoints(Long developerId) {
        LocalDate[] range = monthToDateRange();
        return activityRepository.sumPointsByDeveloperIdAndStatusInAndDateRange(developerId, APPROVED_STATUSES, range[0], range[1]);
    }

    private Long countPendingReview(Long developerId) {
        return activityRepository.countByDeveloperIdAndStatusIn(developerId, List.of(ActivityStatus.PENDING_REVIEW));
    }

    private Long countRejectedThisMonth(Long developerId) {
        LocalDate[] range = monthToDateRange();
        return activityRepository.countByDeveloperIdAndStatusInAndDateRange(developerId, List.of(ActivityStatus.REJECTED), range[0], range[1]);
    }

    private List<ActivityDto> findRecentActivities(Long developerId) {
        return activityRepository.findTop5ByDeveloperIdOrderByCreatedDateDesc(developerId).stream()
                .map(activityMapper::toDto)
                .toList();
    }

    private Map<String, Long> buildDeveloperStatusSummary(Long developerId) {
        Map<String, Long> statusSummary = new LinkedHashMap<>();
        for (ActivityStatus status : ActivityStatus.values()) {
            Long count = activityRepository.countByDeveloperIdAndStatusIn(developerId, List.of(status));
            statusSummary.put(status.name(), defaultLong(count));
        }
        return statusSummary;
    }

    private List<Long> extractSquadIds(User chapterLeader) {
        return squadRepository.findByChapterLeadId(chapterLeader.getId()).stream()
                .map(Squad::getId)
                .toList();
    }

    private DashboardDto emptyChapterLeaderDashboard() {
        DashboardDto dto = new DashboardDto();
        dto.setPendingReviewCount(0L);
        dto.setTeamPointsThisMonth(0.0);
        dto.setActiveDevelopersCount(0L);
        dto.setReviewedThisMonthCount(0L);
        return dto;
    }

    private List<ActivityDto> findPendingReviewActivities(List<Long> squadIds) {
        return activityRepository.findBySquadIdInAndStatus(squadIds, ActivityStatus.PENDING_REVIEW).stream()
                .map(activityMapper::toDto)
                .toList();
    }

    private List<ActivityDto> findAllPendingReviewActivities() {
        return activityRepository.findByStatus(ActivityStatus.PENDING_REVIEW).stream()
                .map(activityMapper::toDto)
                .toList();
    }

    private Map<String, Double> buildWeeklyPointsTrend() {
        Map<String, Double> trend = new LinkedHashMap<>();
        LocalDate today = LocalDate.now();

        for (int i = 4; i >= 0; i--) {
            LocalDate startOfWeek = today.minusWeeks(i).with(DayOfWeek.MONDAY);
            LocalDate endOfWeek = startOfWeek.plusDays(6);

            Double points = activityRepository.sumPointsByStatusInAndDateRange(APPROVED_STATUSES, startOfWeek, endOfWeek);
            int weekNum = startOfWeek.get(WeekFields.ISO.weekOfMonth());
            String weekLabel = startOfWeek.format(DateTimeFormatter.ofPattern("MMM")) + " W" + weekNum;

            trend.put(weekLabel, defaultDouble(points));
        }
        return trend;
    }

    private Map<String, Double> mapPointsResults(List<Object[]> results) {
        Map<String, Double> pointsMap = new LinkedHashMap<>();
        for (Object[] result : results) {
            String key = (String) result[0];
            Number value = (Number) result[1];
            pointsMap.put(key, value != null ? value.doubleValue() : 0.0);
        }
        return pointsMap;
    }

    private LocalDate[] weekToDateRange() {
        LocalDate today = LocalDate.now();
        LocalDate startOfWeek = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        return new LocalDate[]{startOfWeek, today};
    }

    private LocalDate[] monthToDateRange() {
        LocalDate today = LocalDate.now();
        LocalDate startOfMonth = today.withDayOfMonth(1);
        return new LocalDate[]{startOfMonth, today};
    }
    private Double defaultDouble(Double value) {
        return value != null ? value : 0.0;
    }

    private Long defaultLong(Long value) {
        return value != null ? value : 0L;
    }
}