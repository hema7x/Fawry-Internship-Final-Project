package com.intern.team_activity_portal.Dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.intern.team_activity_portal.Enum.NotificationType;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class NotificationDto {
    private Long id;
    private Long recipientId;
    private String recipientName;
    private NotificationType type;
    private String message;
    private Long referenceId;

    @JsonProperty("isRead")
    private boolean isRead;

    private LocalDateTime createdAt;
}
