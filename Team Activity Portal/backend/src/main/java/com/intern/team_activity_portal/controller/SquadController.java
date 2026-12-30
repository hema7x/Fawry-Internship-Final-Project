package com.intern.team_activity_portal.controller;

import com.intern.team_activity_portal.Dto.SquadDto;
import com.intern.team_activity_portal.Service.SquadService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/squad")
public class SquadController {
    private final SquadService squadService;

    public SquadController(SquadService squadService) {
        this.squadService = squadService;
    }

    @PostMapping("/add")
    public ResponseEntity<SquadDto> addSquad(@Valid @RequestBody SquadDto squadDto) {
        SquadDto created = squadService.createSquad(squadDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/viewAll")
    public ResponseEntity<List<SquadDto>> getAllSquads() {
        List<SquadDto> squads = squadService.getAllSquads();
        return ResponseEntity.status(HttpStatus.OK).body(squads);
    }

    @PatchMapping("/update/{id}")
    public ResponseEntity<SquadDto> updateSquad(@PathVariable("id") Long id, @RequestBody SquadDto squadDto) {
        SquadDto updated = squadService.updateSquad(id, squadDto);
        return ResponseEntity.status(HttpStatus.OK).body(updated);
    }

    @DeleteMapping("/delete/{squadid}")
    public ResponseEntity<Void> deleteSquad(@PathVariable("squadid") Long squadId) {
        squadService.deleteSquad(squadId);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }


    @DeleteMapping("/{squadid}/deleteUser/{userid}")
    public ResponseEntity<SquadDto> removeUserFromSquad(@PathVariable("squadid") Long squadId,
                                                        @PathVariable("userid") Long userId) {
        SquadDto updated = squadService.removeUserFromSquad(squadId, userId);
        return ResponseEntity.status(HttpStatus.OK).body(updated);
    }

}
