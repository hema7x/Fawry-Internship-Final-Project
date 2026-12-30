import {HttpClient} from '@angular/common/http';
import {inject, Injectable} from '@angular/core';
import {Observable} from 'rxjs';
import {environment} from '../../../environments/environment';
import {DashboardData} from '../models';

@Injectable({providedIn: 'root'})
export class DashboardService {
    private readonly http = inject(HttpClient);
    private readonly base = environment.apiUrl;

    getDeveloperDashboard(developerId: number): Observable<DashboardData> {
        return this.http.get<DashboardData>(`${this.base}/dashboard/developer/${developerId}`);
    }

    getChapterLeaderDashboard(): Observable<DashboardData> {
        return this.http.get<DashboardData>(`${this.base}/dashboard/chapter-leader`);
    }

    getTeamLeaderDashboard(): Observable<DashboardData> {
        return this.http.get<DashboardData>(`${this.base}/dashboard/team-leader`);
    }
}
