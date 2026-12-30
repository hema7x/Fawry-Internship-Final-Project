package com.intern.team_activity_portal.Dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.intern.team_activity_portal.Enum.Action;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)

public class ActivityReviewDto {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Long id;

    @NotNull(message = "Action is required")
    private Action action;

    private String comment;

    @NotNull(message = "Activity Id is required")
    private Long activityId;

    @NotNull(message = "Reviewer Id is required")
    private Long reviewerId;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String reviewerName;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private LocalDateTime reviewedAt;

    private BigDecimal modifiedDuration;

    private Long activityTypeId;

    private String scope;

    private String description;

    private String userStoryUrl;

    private LocalDate date;
}