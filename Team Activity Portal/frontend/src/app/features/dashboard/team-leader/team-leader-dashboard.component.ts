import {ChangeDetectionStrategy, Component, computed, inject, OnInit, signal,} from '@angular/core';
import {RouterLink} from '@angular/router';
import {DashboardService} from '../../../core/services/dashboard.service';
import {DashboardData} from '../../../core/models';
import {StatCardComponent} from '../../../shared/components/stat-card/stat-card.component';
import {BarChartComponent} from '../../../shared/components/bar-chart/bar-chart.component';
import {LineChartComponent} from '../../../shared/components/line-chart/line-chart.component';
import {IconComponent} from '../../../shared/components/icon/icon.component';
import {AvatarComponent} from '../../../shared/components/avatar/avatar.component';
import {EmptyStateComponent} from '../../../shared/components/empty-state/empty-state.component';
import {LoadingSpinnerComponent} from '../../../shared/components/loading-spinner/loading-spinner.component';
import {formatDate, formatNumber} from '../../../core/utils';

@Component({
    selector: 'app-team-leader-dashboard',
    standalone: true,
    imports: [
        RouterLink,
        StatCardComponent,
        BarChartComponent,
        LineChartComponent,
        IconComponent,
        AvatarComponent,
        EmptyStateComponent,
        LoadingSpinnerComponent,
    ],
    changeDetection: ChangeDetectionStrategy.OnPush,
    templateUrl: './team-leader-dashboard.component.html',
})
export class TeamLeaderDashboardComponent implements OnInit {
    readonly data = signal<DashboardData | null>(null);
    readonly loading = signal(true);
    readonly error = signal('');
    readonly pendingCount = computed(() => this.data()?.pendingReviewCount ?? 0);
    readonly teamPoints = computed(() => this.data()?.teamPointsThisMonth ?? 0);
    readonly activeDevelopers = computed(() => this.data()?.activeDevelopersCount ?? 0);
    readonly activitiesLogged = computed(() => this.data()?.activitiesLoggedThisMonthCount ?? 0);
    readonly pendingActivities = computed(() => this.data()?.pendingReviewActivities ?? []);
    readonly squadSeries = computed(() => {
        const bySquad = this.data()?.pointsBySquad ?? {};
        return [
            {
                name: 'Points',
                color: '#2563eb',
                points: Object.entries(bySquad).map(([label, value]) => ({
                    label,
                    value: Math.round(value * 10) / 10,
                })),
            },
        ];
    });
    readonly weeklyTrendSeries = computed(() => {
        const trend = this.data()?.weeklyPointsTrend ?? {};
        return [
            {
                name: 'Points',
                color: '#2563eb',
                points: Object.entries(trend).map(([label, value]) => ({
                    label,
                    value: Math.round(value * 10) / 10,
                })),
            },
        ];
    });
    formatDate = formatDate;
    formatNumber = formatNumber;
    private readonly dashboardService = inject(DashboardService);

    get monthLabel(): string {
        return new Date().toLocaleDateString('en-US', {month: 'short', year: 'numeric'});
    }

    ngOnInit(): void {
        this.dashboardService.getTeamLeaderDashboard().subscribe({
            next: (d) => {
                this.data.set(d);
                this.loading.set(false);
            },
            error: () => {
                this.error.set('Could not load the dashboard.');
                this.loading.set(false);
            },
        });
    }
}
