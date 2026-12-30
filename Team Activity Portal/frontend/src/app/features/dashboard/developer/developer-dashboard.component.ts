import {NgClass} from '@angular/common';
import {ChangeDetectionStrategy, Component, computed, inject, OnInit, signal,} from '@angular/core';
import {RouterLink} from '@angular/router';
import {HttpErrorResponse} from '@angular/common/http';
import {AuthService} from '../../../core/services/auth.service';
import {ActivityService} from '../../../core/services/activity.service';
import {DashboardService} from '../../../core/services/dashboard.service';
import {Activity, DashboardData} from '../../../core/models';
import {StatCardComponent} from '../../../shared/components/stat-card/stat-card.component';
import {BarChartComponent} from '../../../shared/components/bar-chart/bar-chart.component';
import {StatusBadgeComponent} from '../../../shared/components/status-badge/status-badge.component';
import {IconComponent} from '../../../shared/components/icon/icon.component';
import {AvatarComponent} from '../../../shared/components/avatar/avatar.component';
import {EmptyStateComponent} from '../../../shared/components/empty-state/empty-state.component';
import {LoadingSpinnerComponent} from '../../../shared/components/loading-spinner/loading-spinner.component';
import {formatDate, formatNumber, STATUS_META, weekLabel} from '../../../core/utils';

@Component({
    selector: 'app-developer-dashboard',
    standalone: true,
    imports: [
        RouterLink,
        StatCardComponent,
        BarChartComponent,
        StatusBadgeComponent,
        IconComponent,
        AvatarComponent,
        EmptyStateComponent,
        LoadingSpinnerComponent, NgClass],
    changeDetection: ChangeDetectionStrategy.OnPush,
    templateUrl: './developer-dashboard.component.html',
})
export class DeveloperDashboardComponent implements OnInit {
    readonly auth = inject(AuthService);
    readonly data = signal<DashboardData | null>(null);
    readonly myActivities = signal<Activity[]>([]);
    readonly loading = signal(true);
    readonly weeklySeries = computed(() => {
        const byWeek = new Map<string, { hours: number; points: number }>();
        const order: string[] = [];
        const today = new Date();

        for (let i = 4; i >= 0; i--) {
            const d = new Date(today);
            d.setDate(today.getDate() - i * 7);
            const key = weekLabel(d);
            byWeek.set(key, {hours: 0, points: 0});
            order.push(key);
        }

        for (const activity of this.myActivities()) {
            const key = weekLabel(new Date(activity.date));
            const entry = byWeek.get(key);
            if (entry) {
                entry.hours += Number(activity.duration ?? 0);
                entry.points += Number(activity.points ?? 0);
            }
        }

        return [
            {
                name: 'Hours',
                color: '#2563eb',
                points: order.map((k) => ({label: k, value: Math.round(byWeek.get(k)!.hours * 10) / 10})),
            },
            {
                name: 'Points',
                color: '#10b981',
                points: order.map((k) => ({label: k, value: Math.round(byWeek.get(k)!.points * 10) / 10})),
            },
        ];
    });
    readonly statusEntries = computed(() => {
        const summary = this.data()?.statusSummary ?? {};
        return (Object.keys(STATUS_META) as Array<keyof typeof STATUS_META>).map((status) => ({
            status,
            label: STATUS_META[status].label,
            dot: STATUS_META[status].dot,
            count: summary[status] ?? 0,
        }));
    });
    readonly recentActivities = computed(() => this.data()?.recentActivities ?? []);
    readonly hasTrendData = computed(() =>
        this.weeklySeries().some((s) => s.points.some((p) => p.value > 0))
    );
    formatDate = formatDate;
    formatNumber = formatNumber;
    private readonly dashboardService = inject(DashboardService);
    private readonly activityService = inject(ActivityService);

    get thisWeekHours(): string {
        return formatNumber(this.data()?.thisWeekHours ?? 0);
    }

    get monthlyPoints(): string {
        return formatNumber(this.data()?.monthlyApprovedPoints ?? 0);
    }

    get pendingCount(): string {
        return formatNumber(this.data()?.pendingReviewCount ?? 0);
    }

    get rejectedCount(): string {
        return formatNumber(this.data()?.rejectedThisMonthCount ?? 0);
    }

    get weekRangeLabel(): string {
        const now = new Date();
        const day = (now.getDay() + 6) % 7;
        const monday = new Date(now);
        monday.setDate(now.getDate() - day);
        const sunday = new Date(monday);
        sunday.setDate(monday.getDate() + 6);
        const fmt = (d: Date) =>
            d.toLocaleDateString('en-US', {month: 'short', day: 'numeric'});
        return `${fmt(monday)} – ${fmt(sunday)}`;
    }

    get monthLabel(): string {
        return new Date().toLocaleDateString('en-US', {month: 'long', year: 'numeric'});
    }

    ngOnInit(): void {
        const user = this.auth.snapshot;
        if (!user) return;

        this.dashboardService.getDeveloperDashboard(user.id).subscribe({
            next: (d) => this.data.set(d),
            error: (err: HttpErrorResponse) => this.loading.set(false),
        });

        this.activityService.getMyActivities(user.id).subscribe({
            next: (activities) => {
                this.myActivities.set(activities);
                this.loading.set(false);
            },
            error: () => this.loading.set(false),
        });
    }
}
