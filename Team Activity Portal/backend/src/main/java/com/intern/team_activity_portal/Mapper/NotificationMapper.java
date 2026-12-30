package com.intern.team_activity_portal.Mapper;

import com.intern.team_activity_portal.Dto.NotificationDto;
import com.intern.team_activity_portal.Entity.Notification;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface NotificationMapper {

    @Mapping(source = "recipient.id", target = "recipientId")
    @Mapping(source = "recipient.name", target = "recipientName")
    NotificationDto toDto(Notification notification);

    @Mapping(source = "recipientId", target = "recipient.id")
    Notification toEntity(NotificationDto dto);
}
