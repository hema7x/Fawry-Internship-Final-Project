import {HttpClient} from '@angular/common/http';
import {inject, Injectable} from '@angular/core';
import {Observable} from 'rxjs';
import {environment} from '../../../environments/environment';
import {Role, User} from '../models';

@Injectable({providedIn: 'root'})
export class UserService {
    private readonly http = inject(HttpClient);
    private readonly base = environment.apiUrl;

    getAllUsers(): Observable<User[]> {
        return this.http.get<User[]>(`${this.base}/user/viewall`);
    }

    updateUser(id: number, payload: {
        name?: string;
        email?: string;
        role?: Role;
        squadIds?: number[]
    }): Observable<User> {
        return this.http.patch<User>(`${this.base}/user/update/${id}`, payload);
    }

    deactivateUser(id: number): Observable<void> {
        return this.http.patch<void>(`${this.base}/user/deactivate/${id}`, {});
    }

    reactivateUser(id: number): Observable<void> {
        return this.http.patch<void>(`${this.base}/user/reactivate/${id}`, {});
    }
}