package com.intern.team_activity_portal.Mapper;

import com.intern.team_activity_portal.Dto.ActivityReviewDto;
import com.intern.team_activity_portal.Entity.Activity;
import com.intern.team_activity_portal.Entity.ActivityReview;
import com.intern.team_activity_portal.Entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;


@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface ActivityReviewMapper {

    @Mapping(source = "activity.id", target = "activityId")
    @Mapping(source = "reviewer.id", target = "reviewerId")
    @Mapping(source = "reviewer.name", target = "reviewerName")
    ActivityReviewDto toDto(ActivityReview review);

    @Mapping(target = "id", ignore = true)
    @Mapping(source = "reviewDto.action", target = "action")
    @Mapping(source = "reviewDto.comment", target = "comment")
    @Mapping(source = "activity", target = "activity")
    @Mapping(source = "reviewer", target = "reviewer")
    @Mapping(target = "reviewedAt", expression = "java(java.time.LocalDateTime.now())")
    ActivityReview toEntity(ActivityReviewDto reviewDto, Activity activity, User reviewer);
}