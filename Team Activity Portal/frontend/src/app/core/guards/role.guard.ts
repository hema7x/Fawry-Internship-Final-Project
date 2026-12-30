import {inject} from '@angular/core';
import {CanActivateFn, Router} from '@angular/router';
import {Role} from '../models';
import {AuthService} from '../services/auth.service';

export const roleGuard = (allowed: Role[]): CanActivateFn => {
    return () => {
        const auth = inject(AuthService);
        const router = inject(Router);

        if (!auth.isAuthenticated()) {
            return router.createUrlTree(['/login']);
        }
        if (allowed.includes(auth.role() as Role) || (auth.role() === 'SUPER_ADMIN' && allowed.includes('TEAM_LEADER'))) {
            return true;
        }
        return router.createUrlTree(['/access-denied']);
    };
};
