package com.intern.team_activity_portal.Service;

import com.intern.team_activity_portal.Dto.ActivityTypeDto;
import com.intern.team_activity_portal.Entity.ActivityType;
import com.intern.team_activity_portal.Exception.ResourceNotFoundException;
import com.intern.team_activity_portal.Mapper.ActivityTypeMapper;
import com.intern.team_activity_portal.Repositories.ActivityRepository;
import com.intern.team_activity_portal.Repositories.ActivityTypeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class ActivityTypeService {

    private final ActivityTypeRepository activityTypeRepository;
    private final ActivityRepository activityRepository;
    private final ActivityTypeMapper activityTypeMapper;

    public ActivityTypeDto createActivityType(ActivityTypeDto activityTypeDto) {
        ActivityType activityType = new ActivityType();
        activityTypeMapper.updateEntityFromDto(activityTypeDto, activityType);

        ActivityType savedType = activityTypeRepository.save(activityType);
        return mapToDtoWithUsageCount(savedType);
    }

    @Transactional(readOnly = true)
    public List<ActivityTypeDto> getAllActivityTypes() {
        return activityTypeRepository.findAll().stream()
                .map(this::mapToDtoWithUsageCount)
                .toList();
    }

    public ActivityTypeDto updateActivityType(Long id, ActivityTypeDto activityTypeDto) {
        ActivityType activityType = findActivityTypeById(id);
        activityTypeMapper.updateEntityFromDto(activityTypeDto, activityType);

        ActivityType updated = activityTypeRepository.save(activityType);
        return mapToDtoWithUsageCount(updated);
    }

    public void deleteActivityType(Long id) {
        ActivityType activityType = findActivityTypeById(id);
        activityType.setDeleted(true);
        activityTypeRepository.save(activityType);
    }

    @Transactional(readOnly = true)
    public List<ActivityTypeDto> getActiveActivityTypes() {
        return activityTypeRepository.findByDeletedFalse().stream()
                .map(this::mapToDtoWithUsageCount)
                .toList();
    }

    private ActivityTypeDto mapToDtoWithUsageCount(ActivityType activityType) {
        ActivityTypeDto dto = activityTypeMapper.toDto(activityType);
        dto.setUsageCount((int) activityRepository.countByActivityTypeId(activityType.getId()));
        return dto;
    }

    private ActivityType findActivityTypeById(Long id) {
        return activityTypeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("ActivityType not found with id: " + id));
    }
}