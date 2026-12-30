package com.intern.team_activity_portal.Mapper;

import com.intern.team_activity_portal.Dto.UserDto;
import com.intern.team_activity_portal.Entity.Squad;
import com.intern.team_activity_portal.Entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.util.List;

@Mapper(componentModel = "spring")
public interface UserMapper {

    @Mapping(source = "squads", target = "squadIds", qualifiedByName = "squadsToIds")
    UserDto toDto(User user);

    @Named("squadsToIds")
    default List<Long> squadsToIds(List<Squad> squads) {
        if (squads == null) {
            return List.of();
        }
        return squads.stream()
                .filter(s -> s.getDeleted() == null || !s.getDeleted())
                .map(Squad::getId)
                .toList();
    }
}