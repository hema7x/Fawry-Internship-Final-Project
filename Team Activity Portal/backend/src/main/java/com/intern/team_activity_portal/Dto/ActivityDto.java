package com.intern.team_activity_portal.Dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)

public class ActivityDto {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Long id;

    @NotNull(message = "Developer/Member is required")
    private Long developerId;


    @NotNull(message = "Squad is required")
    private Long squadId;

    @NotNull(message = "Activity type is required")
    private Long activityTypeId;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String status;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String developerName;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String squadName;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Boolean squadDeleted;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String activityTypeName;

    @NotNull(message = "Activity date is required")
    @PastOrPresent(message = "Activity date cannot be in the future")
    private LocalDate date;

    @NotBlank(message = "Scope/Feature name is required and cannot be blank")
    private String scope;

    private String userStoryUrl;

    @NotBlank(message = "Description is required and cannot be blank")
    private String description;

    @NotNull(message = "Duration is required")
    @DecimalMin(value = "0.5", message = "Duration must be at least 0.5 hours")
    private BigDecimal duration;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private BigDecimal weight;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private BigDecimal points;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private LocalDateTime createdDate;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private LocalDateTime submittedDate;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private List<ActivityReviewDto> reviews;

    private String idempotencyKey;

    private Boolean submitForReview;
}
