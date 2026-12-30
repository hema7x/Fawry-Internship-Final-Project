package com.intern.team_activity_portal.Mapper;

import com.intern.team_activity_portal.Dto.ActivityDto;
import com.intern.team_activity_portal.Entity.Activity;
import com.intern.team_activity_portal.Entity.ActivityType;
import com.intern.team_activity_portal.Entity.Squad;
import com.intern.team_activity_portal.Entity.User;
import org.mapstruct.*;

@Mapper(
        componentModel = "spring",
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE,
        unmappedTargetPolicy = ReportingPolicy.IGNORE
)
public interface ActivityMapper {

    @Mapping(source = "developer.id", target = "developerId")
    @Mapping(source = "developer.name", target = "developerName")
    @Mapping(source = "squad.id", target = "squadId")
    @Mapping(source = "squadName", target = "squadName")
    @Mapping(target = "squadDeleted", expression = "java(activity.getSquad() == null || Boolean.TRUE.equals(activity.getSquad().getDeleted()))")
    @Mapping(source = "activityType.id", target = "activityTypeId")
    @Mapping(source = "activityType.name", target = "activityTypeName")
    @Mapping(source = "date", target = "date")
    ActivityDto toDto(Activity activity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "developer", source = "developer")
    @Mapping(target = "squad", source = "squad")
    @Mapping(target = "squadName", source = "squad.name")
    @Mapping(target = "activityType", source = "activityType")
    @Mapping(target = "date", source = "requestDto.date")
    @Mapping(target = "scope", source = "requestDto.scope")
    @Mapping(target = "userStoryUrl", source = "requestDto.userStoryUrl")
    @Mapping(target = "description", source = "requestDto.description")
    @Mapping(target = "duration", source = "requestDto.duration")
    @Mapping(target = "weight", source = "activityType.weight")
    @Mapping(target = "points", ignore = true)
    @Mapping(target = "createdDate", ignore = true)
    @Mapping(target = "submittedDate", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "reviews", ignore = true)
    Activity toEntity(
            ActivityDto requestDto,
            User developer,
            Squad squad,
            ActivityType activityType
    );

    @BeanMapping(
            nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE
    )
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "developer", ignore = true)
    @Mapping(target = "squad", ignore = true)
    @Mapping(target = "squadName", ignore = true)
    @Mapping(target = "activityType", ignore = true)
    @Mapping(target = "weight", ignore = true)
    @Mapping(target = "points", ignore = true)
    @Mapping(target = "createdDate", ignore = true)
    @Mapping(target = "submittedDate", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "reviews", ignore = true)
    @Mapping(target = "date", source = "requestDto.date")
    void updateEntity(
            ActivityDto requestDto,
            @MappingTarget Activity activity
    );
}
