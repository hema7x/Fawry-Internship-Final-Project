package com.intern.team_activity_portal.Dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ActivityLogDto {
    private Long id;
    private Long activityId;
    private String actionType;
    private String performedBy;
    private String description;
    private LocalDateTime timestamp;
}
