package com.intern.team_activity_portal.Dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class DashboardDto {


    private Double thisWeekHours;
    private Double monthlyApprovedPoints;
    private Long pendingReviewCount;
    private Long rejectedThisMonthCount;

    private Double teamPointsThisMonth;
    private Long activeDevelopersCount;
    private Long activitiesLoggedThisMonthCount;
    private Long reviewedThisMonthCount;


    private Map<String, Double> weeklyPointsTrend;
    private Map<String, Double> pointsBySquad;
    private Map<String, Long> statusSummary;


    private List<ActivityDto> recentActivities;
    private List<ActivityDto> pendingReviewActivities;
}