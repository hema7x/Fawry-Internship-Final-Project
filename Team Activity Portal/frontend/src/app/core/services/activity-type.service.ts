import {HttpClient} from '@angular/common/http';
import {inject, Injectable} from '@angular/core';
import {Observable} from 'rxjs';
import {environment} from '../../../environments/environment';
import {ActivityType, Category} from '../models';

@Injectable({providedIn: 'root'})
export class ActivityTypeService {
    private readonly http = inject(HttpClient);
    private readonly base = environment.apiUrl;

    getAllTypes(): Observable<ActivityType[]> {
        return this.http.get<ActivityType[]>(`${this.base}/activitytype/viewall`);
    }

    getActiveTypes(): Observable<ActivityType[]> {
        return this.http.get<ActivityType[]>(`${this.base}/activitytype/active`);
    }

    createType(payload: { name: string; weight: number; category: Category }): Observable<ActivityType> {
        return this.http.post<ActivityType>(`${this.base}/activitytype/add`, payload);
    }

    updateType(id: number, payload: { name?: string; weight?: number; category?: Category }): Observable<ActivityType> {
        return this.http.patch<ActivityType>(`${this.base}/activitytype/update/${id}`, payload);
    }

    deleteType(id: number): Observable<void> {
        return this.http.delete<void>(`${this.base}/activitytype/delete/${id}`);
    }
}
