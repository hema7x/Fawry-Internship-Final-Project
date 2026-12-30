package com.intern.team_activity_portal.Mapper;

import com.intern.team_activity_portal.Dto.ActivityTypeDto;
import com.intern.team_activity_portal.Entity.ActivityType;
import org.mapstruct.*;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface ActivityTypeMapper {

    ActivityTypeDto toDto(ActivityType activityType);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void updateEntityFromDto(ActivityTypeDto dto, @MappingTarget ActivityType entity);
}