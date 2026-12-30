import {inject} from '@angular/core';
import {CanActivateFn, Router} from '@angular/router';
import {AuthService} from '../services/auth.service';
import {ToastService} from '../services/toast.service';

export const authGuard: CanActivateFn = (_route, state) => {
    const auth = inject(AuthService);
    const router = inject(Router);
    const toast = inject(ToastService);

    if (auth.isAuthenticated() && !auth.isTokenExpired()) {
        return true;
    }

    const hadToken = auth.token !== null;
    const isExpired = auth.isTokenExpired();

    auth.logout(false);

    if (hadToken && isExpired) {
        toast.error('Your session has expired. Please sign in again.');
        return router.createUrlTree(['/login'], {
            queryParams: {sessionExpired: 'true', returnUrl: state.url}
        });
    }

    return router.createUrlTree(['/login'], {
        queryParams: {returnUrl: state.url}
    });
};

export const guestGuard: CanActivateFn = () => {
    const auth = inject(AuthService);
    const router = inject(Router);

    if (auth.isAuthenticated() && !auth.isTokenExpired()) {
        return router.createUrlTree(['/dashboard']);
    }
    return true;
};
