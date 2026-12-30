package com.intern.team_activity_portal.Dto;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter

public class RegisterRequest extends BaseRequest {
    private String name;
    private String email;
    private String password;
    private String role;
    private List<Long> squadIds;

}
