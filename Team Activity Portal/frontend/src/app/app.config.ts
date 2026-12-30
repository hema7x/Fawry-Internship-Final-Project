import {ApplicationConfig, provideZoneChangeDetection} from '@angular/core';
import {provideRouter, withComponentInputBinding} from '@angular/router';
import {HashLocationStrategy, LocationStrategy} from '@angular/common';
import {provideHttpClient, withInterceptors} from '@angular/common/http';
import {environment} from '../environments/environment';
import {routes} from './app.routes';
import {authInterceptor} from './core/interceptors/auth.interceptor';

export const appConfig: ApplicationConfig = {
    providers: [
        provideZoneChangeDetection({eventCoalescing: true}),
        provideRouter(routes, withComponentInputBinding()),

        ...(environment.hashRouting
            ? [{provide: LocationStrategy, useClass: HashLocationStrategy}]
            : []),
        provideHttpClient(withInterceptors([authInterceptor])),
    ],
};
