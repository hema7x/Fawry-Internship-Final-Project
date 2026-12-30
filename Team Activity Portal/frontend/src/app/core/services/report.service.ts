import {HttpClient} from '@angular/common/http';
import {inject, Injectable} from '@angular/core';
import {Observable} from 'rxjs';
import {environment} from '../../../environments/environment';
import {IndividualReportDto, TeamReport} from '../models';

@Injectable({providedIn: 'root'})
export class ReportService {
    private readonly http = inject(HttpClient);
    private readonly base = environment.apiUrl;

    getUserReport(userId: number, year: number, month: number): Observable<IndividualReportDto> {
        return this.http.get<IndividualReportDto>(`${this.base}/report/viewUserReport/${userId}/${year}/${month}`);
    }

    getTeamReport(squadId: number, year: number, month: number): Observable<TeamReport> {
        return this.http.get<TeamReport>(`${this.base}/report/viewTeamReport/${squadId}/${year}/${month}`);
    }

    getAllTeamsReport(year: number, month: number): Observable<TeamReport> {
        return this.http.get<TeamReport>(`${this.base}/report/viewAllTeamsReport/${year}/${month}`);
    }

    getChapterLeadReport(year: number, month: number): Observable<TeamReport> {
        return this.http.get<TeamReport>(`${this.base}/report/viewChapterLeadReport/${year}/${month}`);
    }
}
