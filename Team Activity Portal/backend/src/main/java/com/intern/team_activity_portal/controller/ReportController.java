package com.intern.team_activity_portal.controller;

import com.intern.team_activity_portal.Dto.IndividualReportDto;
import com.intern.team_activity_portal.Dto.TeamReportDto;
import com.intern.team_activity_portal.Service.ReportService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequestMapping("/report")
public class ReportController {
    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/viewUserReport/{userId}/{year}/{month}")
    public ResponseEntity<IndividualReportDto> getIndividualReport(
            @PathVariable("userId") Long userId,
            @PathVariable("year") int year,
            @PathVariable("month") int month,
            Authentication authentication) {
        IndividualReportDto report = reportService.getIndividualReport(userId, year, month, authentication.getName());
        return ResponseEntity.status(HttpStatus.OK).body(report);
    }

    @GetMapping("/viewTeamReport/{squadId}/{year}/{month}")
    public ResponseEntity<TeamReportDto> getTeamReport(
            @PathVariable("squadId") Long squadId,
            @PathVariable("year") int year,
            @PathVariable("month") int month,
            Authentication authentication) {

        TeamReportDto report = reportService.getTeamReport(squadId, year, month, authentication.getName());
        return ResponseEntity.status(HttpStatus.OK).body(report);
    }

    @GetMapping("/viewAllTeamsReport/{year}/{month}")
    public ResponseEntity<TeamReportDto> getAllTeamsReport(
            @PathVariable("year") int year,
            @PathVariable("month") int month,
            Authentication authentication) {

        TeamReportDto report = reportService.getTeamReport(null, year, month, authentication.getName());
        return ResponseEntity.status(HttpStatus.OK).body(report);
    }

    @GetMapping("/viewChapterLeadReport/{year}/{month}")
    public ResponseEntity<TeamReportDto> getChapterLeadReport(
            @PathVariable("year") int year,
            @PathVariable("month") int month,
            Authentication authentication) {

        TeamReportDto report = reportService.getTeamReport(null, year, month, authentication.getName());
        return ResponseEntity.status(HttpStatus.OK).body(report);
    }
}
