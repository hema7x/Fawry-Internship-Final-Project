import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Notification } from '../models';

@Injectable({ providedIn: 'root' })
export class NotificationService {
    private readonly http = inject(HttpClient);
    private readonly base = environment.apiUrl;

    getMyNotifications(): Observable<Notification[]> {
        return this.http.get<Notification[]>(`${this.base}/notifications`);
    }

    getUnreadCount(): Observable<{ count: number }> {
        return this.http.get<{ count: number }>(`${this.base}/notifications/unread-count`);
    }

    markAsRead(id: number): Observable<void> {
        return this.http.patch<void>(`${this.base}/notifications/${id}/read`, {});
    }

    markAllAsRead(): Observable<void> {
        return this.http.patch<void>(`${this.base}/notifications/read-all`, {});
    }
}