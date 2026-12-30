package com.intern.team_activity_portal.Mapper;

import com.intern.team_activity_portal.Dto.SquadDto;
import com.intern.team_activity_portal.Entity.Squad;
import com.intern.team_activity_portal.Enum.Role;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", imports = Role.class, unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface SquadMapper {

    @Mapping(source = "chapterLead.id", target = "chapterLeadId")
    @Mapping(source = "chapterLead.name", target = "chapterLeadName")
    @Mapping(target = "developerCount", expression = "java(squad.getUsers() == null ? 0 : (int) squad.getUsers().stream().filter(u -> squad.getChapterLead() == null || !u.getId().equals(squad.getChapterLead().getId())).count())")
    SquadDto toDto(Squad squad);
}
