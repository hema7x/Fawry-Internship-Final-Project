import {Routes} from '@angular/router';
import {authGuard, guestGuard} from './core/guards/auth.guard';
import {roleGuard} from './core/guards/role.guard';

export const routes: Routes = [
    {
        path: '',
        pathMatch: 'full',
        redirectTo: 'login'
    },
    {
        path: 'login',
        canActivate: [guestGuard],
        loadComponent: () =>
            import('./features/login/login.component').then(
                (m) => m.LoginComponent
            ),
        data: {title: 'Sign In'},
    },
    {
        path: '',
        canActivate: [authGuard],
        loadComponent: () =>
            import('./layout/layout.component').then(
                (m) => m.LayoutComponent
            ),
        children: [

            {
                path: 'dashboard',
                loadComponent: () =>
                    import('./features/dashboard/dashboard-page.component').then(
                        (m) => m.DashboardPageComponent
                    ),
                data: {title: 'Dashboard'},
            },

            {
                path: 'my-report',
                canActivate: [roleGuard(['DEVELOPER'])],
                loadComponent: () =>
                    import('./features/reports/individual/individual-report.component').then(
                        (m) => m.IndividualReportComponent
                    ),
                data: {title: 'My Report'},
            },

            {
                path: 'individual-report',
                canActivate: [roleGuard(['CHAPTER_LEADER', 'TEAM_LEADER'])],
                loadComponent: () =>
                    import('./features/reports/individual/individual-report.component').then(
                        (m) => m.IndividualReportComponent
                    ),
                data: {title: 'Individual Report'},
            },

            {
                path: 'squad-report',
                canActivate: [roleGuard(['CHAPTER_LEADER', 'TEAM_LEADER'])],
                loadComponent: () =>
                    import('./features/reports/team/squad-report.component').then(
                        (m) => m.SquadReportComponent
                    ),
                data: {title: 'Squad Report'},
            },

            {
                path: 'squads-report',
                canActivate: [roleGuard(['CHAPTER_LEADER'])],
                loadComponent: () =>
                    import('./features/reports/squads-report/squads-report.component').then(
                        (m) => m.SquadsReportComponent
                    ),
                data: {title: 'Squads Report'},
            },

            {
                path: 'team-report',
                canActivate: [roleGuard(['TEAM_LEADER'])],
                loadComponent: () =>
                    import('./features/reports/team-report/team-report.component').then(
                        (m) => m.TeamReportComponent
                    ),
                data: {title: 'Team Report'},
            },

            {
                path: 'all-activities',
                canActivate: [roleGuard(['TEAM_LEADER'])],
                loadComponent: () =>
                    import('./features/activities/all-activities/all-activities.component').then(
                        (m) => m.AllActivitiesComponent
                    ),
                data: {title: 'All Activities'},
            },

            {
                path: 'activity-types',
                canActivate: [roleGuard(['TEAM_LEADER'])],
                loadComponent: () =>
                    import('./features/activities/activity-types/activity-types.component').then(
                        (m) => m.ActivityTypesComponent
                    ),
                data: {title: 'Activity Types'},
            },

            {
                path: 'add-activity',
                canActivate: [
                    roleGuard(['DEVELOPER', 'TEAM_LEADER', 'CHAPTER_LEADER'])
                ],
                loadComponent: () =>
                    import('./features/activities/add-activity/add-activity.component').then(
                        (m) => m.AddActivityComponent
                    ),
                data: {title: 'Add Activity'},
            },

            {
                path: 'access-denied',
                redirectTo: 'dashboard'
            },

            {
                path: 'my-activities',
                canActivate: [roleGuard(['DEVELOPER', 'CHAPTER_LEADER', 'TEAM_LEADER', 'SUPER_ADMIN'])],
                loadComponent: () =>
                    import('./features/activities/my-activities/my-activities.component').then(
                        (m) => m.MyActivitiesComponent
                    ),
                data: {title: 'My Activities'},
            },

            {
                path: 'edit-activity/:id',
                canActivate: [roleGuard(['DEVELOPER', 'CHAPTER_LEADER', 'TEAM_LEADER', 'SUPER_ADMIN'])],
                loadComponent: () =>
                    import('./features/activities/edit-activity/edit-activity.component').then(
                        (m) => m.EditActivityComponent
                    ),
                data: {title: 'Edit Activity'},
            },

            {
                path: 'activity-details/:id',
                loadComponent: () =>
                    import('./features/activities/activity-details/activity-details.component').then(
                        (m) => m.ActivityDetailsComponent
                    ),
                data: {title: 'Activity Details'},
            },

            {
                path: 'review-queue',
                canActivate: [
                    roleGuard(['TEAM_LEADER', 'CHAPTER_LEADER'])
                ],
                loadComponent: () =>
                    import('./features/review-queue/review-queue.component').then(
                        (m) => m.ReviewQueueComponent
                    ),
                data: {title: 'Review Queue'},
            },

            {
                path: 'team-members',
                canActivate: [roleGuard(['TEAM_LEADER'])],
                loadComponent: () =>
                    import('./features/team-members/team-members.component').then(
                        (m) => m.TeamMembersComponent
                    ),
                data: {title: 'Team Members'},
            },

            {
                path: 'squad-activities',
                canActivate: [roleGuard(['CHAPTER_LEADER', 'TEAM_LEADER', 'SUPER_ADMIN'])],
                loadComponent: () =>
                    import('./features/activities/squad-activities/squad-activities.component').then(
                        (m) => m.SquadActivitiesComponent
                    ),
                data: {title: 'Squad Activities'},
            },

            {
                path: 'squads',
                canActivate: [roleGuard(['TEAM_LEADER'])],
                loadComponent: () =>
                    import('./features/squads/squads.component').then(
                        (m) => m.SquadsComponent
                    ),
                data: {title: 'Squads'},
            },
        ],
    },
];