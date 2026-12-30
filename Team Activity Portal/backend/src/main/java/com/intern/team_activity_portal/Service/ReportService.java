package com.intern.team_activity_portal.Service;

import com.intern.team_activity_portal.Dto.IndividualReportDto;
import com.intern.team_activity_portal.Dto.TeamReportDto;
import com.intern.team_activity_portal.Entity.Activity;
import com.intern.team_activity_portal.Entity.Squad;
import com.intern.team_activity_portal.Entity.User;
import com.intern.team_activity_portal.Enum.ActivityStatus;
import com.intern.team_activity_portal.Enum.Role;
import com.intern.team_activity_portal.Exception.ResourceNotFoundException;
import com.intern.team_activity_portal.Repositories.ActivityRepository;
import com.intern.team_activity_portal.Repositories.SquadRepository;
import com.intern.team_activity_portal.Repositories.UserRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReportService {

    private static final List<ActivityStatus> APPROVED_STATUSES = List.of(
            ActivityStatus.APPROVED,
            ActivityStatus.MODIFIED_APPROVED
    );

    private final ActivityRepository activityRepository;
    private final UserRepository userRepository;
    private final SquadRepository squadRepository;

    @Transactional(readOnly = true)
    public IndividualReportDto getIndividualReport(Long userId, int year, int month, String userEmail) {
        User currentUser = findUserByEmail(userEmail);
        checkViewUserReport(userId, currentUser);

        User targetUser = findUserById(userId);
        LocalDate[] range = resolveDateRange(year, month);
        List<Activity> activities = activityRepository.findByDeveloperIdAndDateRange(userId, range[0], range[1]);

        ReportMetrics metrics = calculateMetrics(activities);

        return new IndividualReportDto(
                userId,
                targetUser.getName(),
                metrics.approvedPoints,
                metrics.approvedHours,
                metrics.pendingCount,
                metrics.rejectedCount,
                metrics.draftsCount
        );
    }

    @Transactional(readOnly = true)
    public TeamReportDto getTeamReport(Long squadId, int year, int month, String userEmail) {
        User currentUser = findUserByEmail(userEmail);
        checkViewTeamReport(currentUser);

        LocalDate[] range = resolveDateRange(year, month);
        SquadReportContext context = resolveSquadReportContext(squadId, currentUser, range);

        ReportMetrics metrics = calculateMetrics(context.activities);

        return new TeamReportDto(
                squadId != null ? squadId : 0L,
                context.reportName,
                metrics.approvedPoints,
                metrics.approvedHours,
                metrics.pendingCount,
                metrics.rejectedCount,
                metrics.draftsCount
        );
    }

    private void checkViewUserReport(Long userId, User currentUser) {
        if (currentUser.getRole() == Role.TEAM_LEADER || currentUser.getRole() == Role.SUPER_ADMIN || currentUser.getId().equals(userId)) {
            return;
        }

        if (currentUser.getRole() == Role.CHAPTER_LEADER) {
            User targetUser = findUserById(userId);
            List<Squad> ledSquads = squadRepository.findByChapterLeadId(currentUser.getId());

            boolean targetInLedSquad = ledSquads.stream()
                    .anyMatch(s -> (s.getUsers() != null && s.getUsers().stream().anyMatch(u -> u.getId().equals(targetUser.getId())))
                            || (targetUser.getSquads() != null && targetUser.getSquads().stream().anyMatch(sq -> sq.getId().equals(s.getId()))));

            if (targetInLedSquad) {
                return;
            }
        }

        throw new AccessDeniedException("You can view reports only for members in your squads");
    }

    private void checkViewTeamReport(User currentUser) {
        if (currentUser.getRole() != Role.TEAM_LEADER && currentUser.getRole() != Role.SUPER_ADMIN && currentUser.getRole() != Role.CHAPTER_LEADER) {
            throw new AccessDeniedException("Security Alert: Only leaders can view squad reports");
        }
    }

    private SquadReportContext resolveSquadReportContext(Long squadId, User currentUser, LocalDate[] range) {
        if (squadId == null) {
            return resolveAllSquadsContext(currentUser, range);
        }
        return resolveSingleSquadContext(squadId, currentUser, range);
    }

    private SquadReportContext resolveAllSquadsContext(User currentUser, LocalDate[] range) {
        if (currentUser.getRole() == Role.TEAM_LEADER || currentUser.getRole() == Role.SUPER_ADMIN) {
            List<Activity> activities = activityRepository.findByDateRange(range[0], range[1]);
            return new SquadReportContext(activities, "All Squads / ACME Corp");
        }

        if (currentUser.getRole() == Role.CHAPTER_LEADER) {
            List<Long> chapterSquadIds = squadRepository.findByChapterLeadId(currentUser.getId()).stream()
                    .map(Squad::getId)
                    .toList();

            List<Activity> activities = chapterSquadIds.isEmpty()
                    ? List.of()
                    : activityRepository.findBySquadIdInAndDateRange(chapterSquadIds, range[0], range[1]);

            return new SquadReportContext(activities, "My Squads Overview");
        }

        throw new AccessDeniedException("Security Alert: Unauthorized");


    }

    private SquadReportContext resolveSingleSquadContext(Long squadId, User currentUser, LocalDate[] range) {
        Squad squad = findSquadById(squadId);

        boolean isAuthorized = currentUser.getRole() == Role.TEAM_LEADER
                || currentUser.getRole() == Role.SUPER_ADMIN
                || (currentUser.getRole() == Role.CHAPTER_LEADER
                && squad.getChapterLead() != null
                && squad.getChapterLead().getId().equals(currentUser.getId()));

        if (!isAuthorized) {
            throw new AccessDeniedException("Security Alert: You can view reports only for squads you lead");
        }

        List<Activity> activities = activityRepository.findBySquadIdAndDateRange(squadId, range[0], range[1]);

        return new SquadReportContext(activities, squad.getName());
    }

    private ReportMetrics calculateMetrics(List<Activity> activities) {
        BigDecimal approvedPoints = BigDecimal.ZERO;
        BigDecimal approvedHours = BigDecimal.ZERO;
        long pendingCount = 0;
        long rejectedCount = 0;
        long draftsCount = 0;

        for (Activity activity : activities) {
            if (APPROVED_STATUSES.contains(activity.getStatus())) {
                if (activity.getPoints() != null) {
                    approvedPoints = approvedPoints.add(activity.getPoints());
                }
                if (activity.getDuration() != null) {
                    approvedHours = approvedHours.add(activity.getDuration());
                }
            } else if (activity.getStatus() == ActivityStatus.REJECTED) {
                rejectedCount++;
            } else if (activity.getStatus() == ActivityStatus.DRAFT) {
                draftsCount++;
            } else if (activity.getStatus() == ActivityStatus.PENDING_REVIEW) {
                pendingCount++;
            }
        }

        return new ReportMetrics(approvedPoints, approvedHours, pendingCount, rejectedCount, draftsCount);
    }

    private LocalDate[] resolveDateRange(int year, int month) {
        YearMonth yearMonth = YearMonth.of(year, month);
        return new LocalDate[]{yearMonth.atDay(1), yearMonth.atEndOfMonth()};
    }

    private User findUserByEmail(String userEmail) {
        return userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + userEmail));
    }

    private User findUserById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }

    private Squad findSquadById(Long id) {
        return squadRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Squad not found with id: " + id));
    }

    private record ReportMetrics(
            BigDecimal approvedPoints,
            BigDecimal approvedHours,
            long pendingCount,
            long rejectedCount,
            long draftsCount
    ) {
    }

    private record SquadReportContext(
            List<Activity> activities,
            String reportName
    ) {
    }
}