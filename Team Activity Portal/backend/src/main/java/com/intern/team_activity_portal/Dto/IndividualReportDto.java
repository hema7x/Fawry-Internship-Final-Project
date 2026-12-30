package com.intern.team_activity_portal.Dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)

public class IndividualReportDto {
    private Long developerId;
    private String developerName;
    private BigDecimal approvedPoints;
    private BigDecimal approvedHours;
    private long pendingCount;
    private long rejectedCount;
    private long draftsCount;
}