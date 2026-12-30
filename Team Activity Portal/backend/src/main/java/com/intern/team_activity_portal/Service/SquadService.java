package com.intern.team_activity_portal.Service;

import com.intern.team_activity_portal.Dto.SquadDto;
import com.intern.team_activity_portal.Entity.Squad;
import com.intern.team_activity_portal.Entity.User;
import com.intern.team_activity_portal.Enum.NotificationType;
import com.intern.team_activity_portal.Exception.ResourceNotFoundException;
import com.intern.team_activity_portal.Mapper.SquadMapper;
import com.intern.team_activity_portal.Repositories.ActivityRepository;
import com.intern.team_activity_portal.Repositories.SquadRepository;
import com.intern.team_activity_portal.Repositories.UserRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class SquadService {

    private final SquadRepository squadRepository;
    private final UserRepository userRepository;
    private final ActivityRepository activityRepository;
    private final SquadMapper squadMapper;
    private final NotificationService notificationService;

    public SquadDto createSquad(SquadDto squadDto) {
        User chapterLead = findUserById(squadDto.getChapterLeadId(), "Chapter Lead not found with id: ");

        Squad squad = new Squad();
        squad.setName(squadDto.getName());
        squad.setChapterLead(chapterLead);

        if (squad.getUsers().stream().noneMatch(u -> u.getId().equals(chapterLead.getId()))) {
            squad.getUsers().add(chapterLead);
        }

        Squad savedSquad = squadRepository.save(squad);

        if (chapterLead.getSquads().stream().noneMatch(s -> s.getId().equals(savedSquad.getId()))) {
            chapterLead.getSquads().add(savedSquad);
            userRepository.save(chapterLead);
        }

        notificationService.sendNotification(
                chapterLead,
                NotificationType.MEMBER_ADDED_TO_SQUAD,
                "You have been assigned as Chapter Lead for new squad: " + savedSquad.getName(),
                savedSquad.getId()
        );
        notificationService.notifyLeadership(
                NotificationType.SQUAD_CREATED,
                "New squad '" + savedSquad.getName() + "' was created with Chapter Lead " + chapterLead.getName(),
                savedSquad.getId(),
                null
        );

        return mapToDtoWithActivityCount(savedSquad);
    }

    @Transactional(readOnly = true)
    public List<SquadDto> getAllSquads() {
        Map<Long, Integer> countsMap = activityRepository.countActivitiesGroupBySquad().stream()
                .collect(Collectors.toMap(
                        row -> (Long) row[0],
                        row -> ((Long) row[1]).intValue()
                ));

        return squadRepository.findAllWithChapterLead().stream()
                .map(squad -> {
                    SquadDto dto = squadMapper.toDto(squad);
                    dto.setTotalActivities(countsMap.getOrDefault(squad.getId(), 0));
                    return dto;
                })
                .toList();
    }

    public SquadDto updateSquad(Long id, SquadDto squadDto) {
        Squad squad = findSquadById(id);
        applySquadUpdates(squad, squadDto);

        Squad updatedSquad = squadRepository.saveAndFlush(squad);
        return mapToDtoWithActivityCount(updatedSquad);
    }

    public void deleteSquad(Long squadId) {
        Squad squad = findSquadById(squadId);

        squad.setDeleted(true);
        squad.clearUsers();
        squadRepository.save(squad);

        notificationService.notifyChapterLead(
                squad,
                NotificationType.MEMBER_REMOVED_FROM_SQUAD,
                "Squad '" + squad.getName() + "' was deleted/deactivated",
                squad.getId(),
                null
        );
        notificationService.notifyLeadership(
                NotificationType.MEMBER_REMOVED_FROM_SQUAD,
                "Squad '" + squad.getName() + "' was deleted/deactivated",
                squad.getId(),
                null
        );
    }

    public SquadDto removeUserFromSquad(Long squadId, Long userId) {
        Squad squad = findSquadById(squadId);
        User user = findUserById(userId, "User not found with id: ");

        user.getSquads().removeIf(s -> s.getId().equals(squadId));
        userRepository.save(user);

        notificationService.sendNotification(
                user,
                NotificationType.MEMBER_REMOVED_FROM_SQUAD,
                "You have been removed from squad: " + squad.getName(),
                squad.getId()
        );
        notificationService.notifyChapterLead(
                squad,
                NotificationType.MEMBER_REMOVED_FROM_SQUAD,
                user.getName() + " was removed from squad " + squad.getName(),
                squad.getId(),
                user.getId()
        );
        notificationService.notifyLeadership(
                NotificationType.MEMBER_REMOVED_FROM_SQUAD,
                user.getName() + " was removed from squad " + squad.getName(),
                squad.getId(),
                null
        );

        return mapToDtoWithActivityCount(squad);
    }

    @Transactional(readOnly = true)
    public List<Squad> getSquadsByIds(List<Long> squadIds) {
        List<Squad> squads = squadRepository.findAllById(squadIds);

        if (squads.size() != squadIds.size()) {
            throw new ResourceNotFoundException("One or more squad IDs are invalid");
        }

        return squads;
    }

    private SquadDto mapToDtoWithActivityCount(Squad squad) {
        SquadDto dto = squadMapper.toDto(squad);
        dto.setTotalActivities((int) activityRepository.countBySquadId(squad.getId()));
        return dto;
    }

    private void applySquadUpdates(Squad squad, SquadDto squadDto) {
        if (squadDto.getName() != null && !squadDto.getName().isBlank()) {
            squad.setName(squadDto.getName());
        }

        if (squadDto.getChapterLeadId() != null) {
            User oldChapterLead = squad.getChapterLead();
            if (oldChapterLead == null || !oldChapterLead.getId().equals(squadDto.getChapterLeadId())) {
                User newChapterLead = findUserById(squadDto.getChapterLeadId(), "Chapter Lead not found with id: ");

                if (oldChapterLead != null) {
                    squad.getUsers().removeIf(u -> u.getId().equals(oldChapterLead.getId()));
                    oldChapterLead.getSquads().removeIf(s -> s.getId().equals(squad.getId()));
                    userRepository.save(oldChapterLead);
                }

                squad.setChapterLead(newChapterLead);

                if (squad.getUsers().stream().noneMatch(u -> u.getId().equals(newChapterLead.getId()))) {
                    squad.getUsers().add(newChapterLead);
                }

                if (newChapterLead.getSquads().stream().noneMatch(s -> s.getId().equals(squad.getId()))) {
                    newChapterLead.getSquads().add(squad);
                    userRepository.save(newChapterLead);
                }
            }
        }
    }

    private Squad findSquadById(Long id) {
        return squadRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Squad not found with id: " + id));
    }

    private User findUserById(Long id, String exceptionMessagePrefix) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(exceptionMessagePrefix + id));
    }
}