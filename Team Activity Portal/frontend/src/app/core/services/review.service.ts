import {HttpClient} from '@angular/common/http';
import {inject, Injectable} from '@angular/core';
import {Observable} from 'rxjs';
import {environment} from '../../../environments/environment';
import {Review, ReviewPayload} from '../models';

@Injectable({providedIn: 'root'})
export class ReviewService {
    private readonly http = inject(HttpClient);
    private readonly base = environment.apiUrl;

    createReview(payload: ReviewPayload): Observable<Review> {
        return this.http.post<Review>(`${this.base}/review/add`, payload);
    }

    getReviewsByActivity(activityId: number): Observable<Review[]> {
        return this.http.get<Review[]>(`${this.base}/review/viewReviewByActivity/${activityId}`);
    }
}
