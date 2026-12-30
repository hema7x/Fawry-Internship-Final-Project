package com.intern.team_activity_portal.Mapper;

import com.intern.team_activity_portal.Dto.ActivityLogDto;
import com.intern.team_activity_portal.Entity.ActivityLog;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ActivityLogMapper {

    @Mapping(source = "activity.id", target = "activityId")
    ActivityLogDto toDto(ActivityLog log);

    @Mapping(source = "activityId", target = "activity.id")
    ActivityLog toEntity(ActivityLogDto dto);
}
