package com.intern.team_activity_portal.Dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SquadDto {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Long id;

    @NotBlank(message = "Name is required")
    private String name;

    @NotNull(message = "Chapter Id is required")
    private Long chapterLeadId;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String chapterLeadName;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Integer developerCount;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Integer totalActivities;
}