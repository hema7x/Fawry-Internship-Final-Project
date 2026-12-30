package com.intern.team_activity_portal.controller;

import com.intern.team_activity_portal.Dto.UserDto;
import com.intern.team_activity_portal.Service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/user")
public class UserController {
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }


    @GetMapping("/viewall")
    public ResponseEntity<List<UserDto>> getAllUsers() {
        List<UserDto> users = userService.getAllUsers();
        return ResponseEntity.status(HttpStatus.OK).body(users);
    }

    @PatchMapping("/update/{id}")
    public ResponseEntity<UserDto> updateUser(@PathVariable("id") Long id, @RequestBody UserDto userDto) {
        UserDto updated = userService.updateUser(id, userDto);
        return ResponseEntity.status(HttpStatus.OK).body(updated);
    }

    @PatchMapping("/changepassword/{id}")
    public ResponseEntity<Void> changePassword(@PathVariable("id") Long id,
                                               @RequestBody Map<String, String> body) {
        userService.changePassword(id, body.get("oldPassword"), body.get("newPassword"));
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }

    @PatchMapping("/deactivate/{id}")
    public ResponseEntity<Void> deactivateUser(@PathVariable("id") Long id) {
        userService.deactivateUser(id);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }

    @PatchMapping("/reactivate/{id}")
    public ResponseEntity<Void> reactivateUser(@PathVariable("id") Long id) {
        userService.reactivateUser(id);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }
}
