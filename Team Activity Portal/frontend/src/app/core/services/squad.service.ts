import {HttpClient} from '@angular/common/http';
import {inject, Injectable} from '@angular/core';
import {Observable} from 'rxjs';
import {environment} from '../../../environments/environment';
import {Squad} from '../models';

@Injectable({providedIn: 'root'})
export class SquadService {
    private readonly http = inject(HttpClient);
    private readonly base = environment.apiUrl;

    getAllSquads(): Observable<Squad[]> {
        return this.http.get<Squad[]>(`${this.base}/squad/viewAll`);
    }

    createSquad(payload: { name: string; chapterLeadId: number }): Observable<Squad> {
        return this.http.post<Squad>(`${this.base}/squad/add`, payload);
    }

    updateSquad(id: number, payload: { name?: string; chapterLeadId?: number }): Observable<Squad> {
        return this.http.patch<Squad>(`${this.base}/squad/update/${id}`, payload);
    }

    deleteSquad(id: number): Observable<void> {
        return this.http.delete<void>(`${this.base}/squad/delete/${id}`);
    }

    removeUserFromSquad(squadId: number, userId: number): Observable<Squad> {
        return this.http.delete<Squad>(`${this.base}/squad/${squadId}/deleteUser/${userId}`);
    }
}
