import {HttpClient, HttpParams} from '@angular/common/http';
import {inject, Injectable} from '@angular/core';
import {Observable} from 'rxjs';
import {environment} from '../../../environments/environment';
import {Activity, ActivityLog, ActivityPayload} from '../models';

export interface PageResponse<T> {
    content: T[];
    totalElements: number;
    totalPages: number;
    size: number;
    number: number;
}

@Injectable({providedIn: 'root'})
export class ActivityService {
    private readonly http = inject(HttpClient);
    private readonly base = environment.apiUrl;

    addActivity(payload: ActivityPayload): Observable<Activity> {
        return this.http.post<Activity>(`${this.base}/activity/add`, payload);
    }

    updateActivity(id: number, payload: Partial<ActivityPayload>): Observable<Activity> {
        return this.http.patch<Activity>(`${this.base}/activity/update/${id}`, payload);
    }

    deleteActivity(id: number): Observable<void> {
        return this.http.delete<void>(`${this.base}/activity/delete/${id}`);
    }

    submitActivity(id: number): Observable<Activity> {
        return this.http.patch<Activity>(`${this.base}/activity/${id}/submit`, {});
    }

    getMyActivities(developerId: number): Observable<Activity[]> {
        return this.http.get<Activity[]>(`${this.base}/activity/developer/${developerId}`);
    }

    getSquadActivities(squadId: number): Observable<Activity[]> {
        return this.http.get<Activity[]>(`${this.base}/activity/squad/${squadId}`);
    }

    getAllActivities(page: number = 0, size?: number, sortDir?: 'asc' | 'desc'): Observable<PageResponse<Activity>> {
        let params = new HttpParams().set('page', page.toString());
        if (size !== undefined && size !== null) {
            params = params.set('size', size.toString());
        }
        if (sortDir) {
            params = params.set('sortDir', sortDir);
        }

        return this.http.get<PageResponse<Activity>>(`${this.base}/activity/viewall`, {params});
    }

    getPendingReviews(): Observable<Activity[]> {
        return this.http.get<Activity[]>(`${this.base}/activity/pendingreviews`);
    }

    getActivityById(id: number): Observable<Activity> {
        return this.http.get<Activity>(`${this.base}/activity/${id}`);
    }

    getActivityLogs(activityId: number): Observable<ActivityLog[]> {
        return this.http.get<ActivityLog[]>(`${this.base}/activity/${activityId}/logs`);
    }
}