package com.intern.team_activity_portal.Service;

import com.intern.team_activity_portal.Dto.ActivityDto;
import com.intern.team_activity_portal.Entity.Activity;
import com.intern.team_activity_portal.Entity.ActivityType;
import com.intern.team_activity_portal.Entity.Squad;
import com.intern.team_activity_portal.Entity.User;
import com.intern.team_activity_portal.Mapper.ActivityMapper;
import com.intern.team_activity_portal.Mapper.ActivityMapperImpl;
import com.intern.team_activity_portal.Mapper.SquadMapper;
import com.intern.team_activity_portal.Repositories.ActivityRepository;
import com.intern.team_activity_portal.Repositories.SquadRepository;
import com.intern.team_activity_portal.Repositories.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SquadServiceSoftDeleteTest {

    @Mock
    private SquadRepository squadRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ActivityRepository activityRepository;

    @Mock
    private SquadMapper squadMapper;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private SquadService squadService;

    private ActivityMapper activityMapper;

    @BeforeEach
    void setUp() {
        activityMapper = new ActivityMapperImpl();
    }

    @Test
    @DisplayName("deleteSquad should mark squad as deleted=true, clear users, and save without deleting entity or unlinking activities")
    void deleteSquad_shouldSoftDelete_andNotUnlinkActivities() {
        Long squadId = 10L;
        Squad squad = new Squad();
        squad.setId(squadId);
        squad.setName("Core Squad");
        squad.setDeleted(false);

        User member = new User();
        member.setId(1L);
        member.setName("Developer 1");
        member.setSquads(new ArrayList<>(List.of(squad)));

        squad.setUsers(new ArrayList<>(List.of(member)));

        when(squadRepository.findById(squadId)).thenReturn(Optional.of(squad));
        when(squadRepository.save(any(Squad.class))).thenAnswer(invocation -> invocation.getArgument(0));

        squadService.deleteSquad(squadId);

        ArgumentCaptor<Squad> captor = ArgumentCaptor.forClass(Squad.class);
        verify(squadRepository).save(captor.capture());
        Squad saved = captor.getValue();

        assertTrue(saved.getDeleted(), "Squad deleted flag must be true");
        assertTrue(saved.getUsers().isEmpty(), "Squad users must be cleared");
        verify(squadRepository, never()).delete(any(Squad.class));
        verify(activityRepository, never()).findBySquadId(anyLong());
        verify(activityRepository, never()).saveAllAndFlush(any());
    }

    @Test
    @DisplayName("ActivityMapper should map squadDeleted=true when squad entity is null")
    void activityMapper_shouldMapSquadDeletedTrue_whenSquadIsNull() {
        Activity activity = new Activity();
        activity.setId(1L);
        activity.setSquad(null);
        activity.setSquadName("Archived Squad");
        activity.setDate(LocalDate.now());

        User dev = new User();
        dev.setId(1L);
        dev.setName("Dev");
        activity.setDeveloper(dev);

        ActivityType type = new ActivityType();
        type.setId(2L);
        type.setName("Bug Fix");
        activity.setActivityType(type);

        ActivityDto dto = activityMapper.toDto(activity);

        assertNotNull(dto);
        assertNull(dto.getSquadId());
        assertEquals("Archived Squad", dto.getSquadName());
        assertTrue(dto.getSquadDeleted(), "squadDeleted must be true when squad is null");
    }

    @Test
    @DisplayName("ActivityMapper should map squadDeleted=true when squad entity has deleted=true")
    void activityMapper_shouldMapSquadDeletedTrue_whenSquadDeletedIsTrue() {
        Squad deletedSquad = new Squad();
        deletedSquad.setId(5L);
        deletedSquad.setName("Deleted Squad");
        deletedSquad.setDeleted(true);

        Activity activity = new Activity();
        activity.setId(2L);
        activity.setSquad(deletedSquad);
        activity.setSquadName("Deleted Squad");
        activity.setDate(LocalDate.now());

        User dev = new User();
        dev.setId(1L);
        dev.setName("Dev");
        activity.setDeveloper(dev);

        ActivityType type = new ActivityType();
        type.setId(2L);
        type.setName("Feature");
        activity.setActivityType(type);

        ActivityDto dto = activityMapper.toDto(activity);

        assertNotNull(dto);
        assertEquals(5L, dto.getSquadId());
        assertEquals("Deleted Squad", dto.getSquadName());
        assertTrue(dto.getSquadDeleted(), "squadDeleted must be true when squad.getDeleted() is true");
    }

    @Test
    @DisplayName("ActivityMapper should map squadDeleted=false when squad entity has deleted=false")
    void activityMapper_shouldMapSquadDeletedFalse_whenSquadDeletedIsFalse() {
        Squad activeSquad = new Squad();
        activeSquad.setId(8L);
        activeSquad.setName("Active Squad");
        activeSquad.setDeleted(false);

        Activity activity = new Activity();
        activity.setId(3L);
        activity.setSquad(activeSquad);
        activity.setSquadName("Active Squad");
        activity.setDate(LocalDate.now());

        User dev = new User();
        dev.setId(1L);
        dev.setName("Dev");
        activity.setDeveloper(dev);

        ActivityType type = new ActivityType();
        type.setId(1L);
        type.setName("Design");
        activity.setActivityType(type);

        ActivityDto dto = activityMapper.toDto(activity);

        assertNotNull(dto);
        assertEquals(8L, dto.getSquadId());
        assertEquals("Active Squad", dto.getSquadName());
        assertFalse(dto.getSquadDeleted(), "squadDeleted must be false when squad is active");
    }
}
