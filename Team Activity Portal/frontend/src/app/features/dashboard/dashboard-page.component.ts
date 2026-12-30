import {ChangeDetectionStrategy, Component, computed, inject} from '@angular/core';
import {AuthService} from '../../core/services/auth.service';
import {DeveloperDashboardComponent} from './developer/developer-dashboard.component';
import {ChapterLeaderDashboardComponent} from './chapter-leader/chapter-leader-dashboard.component';
import {TeamLeaderDashboardComponent} from './team-leader/team-leader-dashboard.component';

@Component({
    selector: 'app-dashboard-page',
    standalone: true,
    imports: [DeveloperDashboardComponent, ChapterLeaderDashboardComponent, TeamLeaderDashboardComponent],
    changeDetection: ChangeDetectionStrategy.OnPush,
    template: `
        @if (role() === 'DEVELOPER') {
            <app-developer-dashboard/>
        } @else if (role() === 'CHAPTER_LEADER') {
            <app-chapter-leader-dashboard/>
        } @else {
            <app-team-leader-dashboard/>
        }
    `,
})
export class DashboardPageComponent {
    private readonly auth = inject(AuthService);
    readonly role = computed(() => this.auth.role());
}
