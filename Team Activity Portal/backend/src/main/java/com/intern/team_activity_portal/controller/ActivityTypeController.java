package com.intern.team_activity_portal.controller;

import com.intern.team_activity_portal.Dto.ActivityTypeDto;
import com.intern.team_activity_portal.Service.ActivityTypeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/activitytype")
public class ActivityTypeController {
    private final ActivityTypeService activityTypeService;

    public ActivityTypeController(ActivityTypeService activityTypeService) {
        this.activityTypeService = activityTypeService;
    }

    @PostMapping("/add")
    public ResponseEntity<ActivityTypeDto> addActivityType(@Valid @RequestBody ActivityTypeDto activityTypeDto) {
        ActivityTypeDto created = activityTypeService.createActivityType(activityTypeDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/viewall")
    public ResponseEntity<List<ActivityTypeDto>> getAllActivityTypes() {
        List<ActivityTypeDto> types = activityTypeService.getAllActivityTypes();
        return ResponseEntity.status(HttpStatus.OK).body(types);
    }

    @PatchMapping("/update/{id}")
    public ResponseEntity<ActivityTypeDto> updateActivityType(@PathVariable("id") Long id,
                                                              @RequestBody ActivityTypeDto activityTypeDto) {
        ActivityTypeDto updated = activityTypeService.updateActivityType(id, activityTypeDto);
        return ResponseEntity.status(HttpStatus.OK).body(updated);
    }

    @DeleteMapping("/delete/{id}")
    public ResponseEntity<Void> deleteActivityType(@PathVariable("id") Long id) {
        activityTypeService.deleteActivityType(id);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }

    @GetMapping("/active")
    public ResponseEntity<List<ActivityTypeDto>> getActiveActivityTypes() {
        List<ActivityTypeDto> activeTypes = activityTypeService.getActiveActivityTypes();
        return ResponseEntity.status(HttpStatus.OK).body(activeTypes);
    }
}
