import {HttpErrorResponse, HttpEvent, HttpHandlerFn, HttpInterceptorFn, HttpRequest,} from '@angular/common/http';
import {inject} from '@angular/core';
import {Router} from '@angular/router';
import {catchError, Observable, throwError} from 'rxjs';
import {environment} from '../../../environments/environment';
import {AuthService} from '../services/auth.service';
import {ToastService} from '../services/toast.service';

let isHandlingSessionExpiry = false;

export const authInterceptor: HttpInterceptorFn = (
    req: HttpRequest<unknown>,
    next: HttpHandlerFn
): Observable<HttpEvent<unknown>> => {
    const auth = inject(AuthService);
    const router = inject(Router);
    const toast = inject(ToastService);

    let url = req.url;

    if (environment.useGateway && !req.url.startsWith('http')) {
        const sep = url.includes('?') ? '&' : '?';
        url = `${url}${sep}XTransformPort=${environment.gatewayPort}`;
    }

    const token = auth.token;
    const cloned = token
        ? req.clone({url, setHeaders: {Authorization: `Bearer ${token}`}})
        : req.clone({url});

    return next(cloned).pipe(
        catchError((error: HttpErrorResponse) => {
            const isLogin = req.url.includes('/auth/login');
            const isChangePassword = req.url.includes('/user/changepassword');
            const isUsersList = req.url.includes('/auth/users/list');

            const isSessionExpired =
                !isLogin &&
                !isChangePassword &&
                !isUsersList &&
                (error.status === 401 || (error.status === 403 && auth.isTokenExpired()));

            if (isSessionExpired) {
                if (!isHandlingSessionExpiry) {
                    isHandlingSessionExpiry = true;
                    auth.logout(false);
                    router.navigate(['/login'], {queryParams: {sessionExpired: 'true'}});
                    toast.error('Your session has expired. Please sign in again.');
                    setTimeout(() => {
                        isHandlingSessionExpiry = false;
                    }, 2500);
                }
            } else if (error.status === 403) {
                toast.error('Access denied: you do not have permission for this action.');
            }
            return throwError(() => error);
        })
    );
};
