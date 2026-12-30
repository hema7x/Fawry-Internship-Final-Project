import {CommonModule, NgClass} from '@angular/common';
import {ChangeDetectionStrategy, Component, computed, inject, Input, OnInit, signal,} from '@angular/core';
import {FormsModule} from '@angular/forms';
import {forkJoin} from 'rxjs';
import {AuthService} from '../../../core/services/auth.service';
import {ActivityService} from '../../../core/services/activity.service';
import {ReportService} from '../../../core/services/report.service';
import {ToastService} from '../../../core/services/toast.service';
import {Activity, TeamReport} from '../../../core/models';
import {IconComponent} from '../../../shared/components/icon/icon.component';
import {StatCardComponent} from '../../../shared/components/stat-card/stat-card.component';
import {LineChartComponent} from '../../../shared/components/line-chart/line-chart.component';
import {HbarListComponent} from '../../../shared/components/hbar-list/hbar-list.component';
import {BarChartComponent} from '../../../shared/components/bar-chart/bar-chart.component';
import {EmptyStateComponent} from '../../../shared/components/empty-state/empty-state.component';
import {LoadingSpinnerComponent} from '../../../shared/components/loading-spinner/loading-spinner.component';
import {StatusBadgeComponent} from '../../../shared/components/status-badge/status-badge.component';
import {AvatarComponent} from '../../../shared/components/avatar/avatar.component';
import {downloadCsv, formatDate, formatHours, formatNumber, monthLabel, recentMonths} from '../../../core/utils';
import {filterMonth, pointsByDeveloper, pointsBySquad, pointsByType, weeklySeries,} from '../report-utils';

type Tab = 'overview' | 'squads' | 'developers' | 'table';

@Component({
    selector: 'app-aggregate-report',
    standalone: true,
    imports: [
        CommonModule,
        FormsModule,
        IconComponent,
        StatCardComponent,
        LineChartComponent,
        HbarListComponent,
        BarChartComponent,
        EmptyStateComponent,
        LoadingSpinnerComponent,
        StatusBadgeComponent,
        AvatarComponent, NgClass],
    changeDetection: ChangeDetectionStrategy.OnPush,
    templateUrl: './aggregate-report.component.html',
})
export class AggregateReportComponent implements OnInit {
    @Input() mode: 'chapter' | 'team' = 'chapter';

    readonly auth = inject(AuthService);
    readonly months = recentMonths(12);
    readonly selectedMonth = signal(this.months[0]);
    readonly activeTab = signal<Tab>('overview');
    readonly report = signal<TeamReport | null>(null);
    readonly monthActivities = signal<Activity[]>([]);
    readonly loading = signal(true);
    currentPage: number = 1;
    pageSize: number = 10;
    pageSizeOptions: number[] = [10, 25, 50];
    readonly Math = Math;
    readonly isChapter = computed(() => this.mode === 'chapter');
    readonly title = computed(() => (this.auth.role() === 'TEAM_LEADER' ? 'Team Report' : 'Squads Report'));
    readonly trend = computed(() => weeklySeries(this.monthActivities()));
    readonly byType = computed(() => pointsByType(this.monthActivities()));
    readonly bySquad = computed(() => pointsBySquad(this.monthActivities()));
    readonly byDeveloper = computed(() => pointsByDeveloper(this.monthActivities()));
    readonly hasTrend = computed(() => this.trend()[0].points.some((p) => p.value > 0));
    readonly contributors = computed(
        () => new Set(this.monthActivities().filter((a) => a.status === 'APPROVED' || a.status === 'MODIFIED_APPROVED').map((a) => a.developerId)).size
    );
    readonly developerSeries = computed(() => [
        {name: 'Points', color: '#2563eb', points: this.byDeveloper().slice(0, 10)},
    ]);
    readonly squadHours = computed(() => {
        const map = new Map<string, number>();
        for (const a of this.monthActivities()) {
            if (a.status !== 'APPROVED' && a.status !== 'MODIFIED_APPROVED') continue;
            map.set(a.squadName, (map.get(a.squadName) ?? 0) + Number(a.duration ?? 0));
        }
        return [...map.entries()]
            .map(([label, value]) => ({label, value: Math.round(value * 10) / 10}))
            .sort((x, y) => y.value - x.value);
    });
    readonly squadSeries = computed(() => [
        {name: 'Points', color: '#2563eb', points: this.bySquad()},
        {name: 'Hours', color: '#10b981', points: this.squadHours()},
    ]);
    readonly squadCards = computed(() => {
        const map = new Map<string, { points: number; hours: number; activities: number; developers: Set<number> }>();
        for (const a of this.monthActivities()) {
            if (a.status !== 'APPROVED' && a.status !== 'MODIFIED_APPROVED') continue;
            const entry = map.get(a.squadName) ?? {points: 0, hours: 0, activities: 0, developers: new Set<number>()};
            entry.points += Number(a.points ?? 0);
            entry.hours += Number(a.duration ?? 0);
            entry.activities += 1;
            entry.developers.add(a.developerId);
            map.set(a.squadName, entry);
        }
        const totalPoints = [...map.values()].reduce((s, v) => s + v.points, 0);
        return [...map.entries()]
            .map(([name, v]) => ({
                name,
                points: Math.round(v.points * 10) / 10,
                hours: Math.round(v.hours * 10) / 10,
                activities: v.activities,
                developers: v.developers.size,
                pct: totalPoints > 0 ? Math.round((v.points / totalPoints) * 100) : 0,
            }))
            .sort((x, y) => y.points - x.points);
    });
    readonly squadColors = ['bg-blue-600', 'bg-emerald-600', 'bg-purple-600', 'bg-amber-500', 'bg-rose-500', 'bg-sky-600', 'bg-teal-600', 'bg-orange-500'];
    formatDate = formatDate;
    formatNumber = formatNumber;
    formatHours = formatHours;
    private readonly activityService = inject(ActivityService);
    private readonly reportService = inject(ReportService);
    private readonly toast = inject(ToastService);

    get totalItemsCount(): number {
        return this.monthActivities().length;
    }

    get totalPagesCount(): number {
        return Math.max(1, Math.ceil(this.totalItemsCount / this.pageSize));
    }

    get pageNumbers(): number[] {
        return Array.from({length: this.totalPagesCount}, (_, i) => i + 1);
    }

    get visibleActivities(): Activity[] {
        const start = (this.currentPage - 1) * this.pageSize;
        return this.monthActivities().slice(start, start + this.pageSize);
    }

    goToPage(p: number): void {
        if (p >= 1 && p <= this.totalPagesCount) {
            this.currentPage = p;
        }
    }

    changePageSize(val: any): void {
        this.pageSize = Number(val);
        this.currentPage = 1;
    }

    ngOnInit(): void {
        this.load();
    }

    onMonthChange(): void {
        this.currentPage = 1;
        this.load();
    }

    setTab(tab: Tab): void {
        this.activeTab.set(tab);
        if (tab === 'table') {
            this.currentPage = 1;
        }
    }

    squadColor(index: number): string {
        return this.squadColors[index % this.squadColors.length];
    }

    exportExcel(): void {
        const m = this.selectedMonth();
        const rows: (string | number | null)[][] = [
            [this.title(), monthLabel(m.year, m.month)],
            [],
            ['Date', 'Developer', 'Squad', 'Activity Type', 'Scope', 'Status', 'Duration (h)', 'Points'],
            ...this.monthActivities().map((a) => [
                formatDate(a.date),
                a.developerName,
                a.squadName,
                a.activityTypeName,
                a.scope,
                a.status,
                a.duration,
                a.points,
            ]),
        ];
        downloadCsv(`${this.title().toLowerCase().replace(/\s+/g, '-')}-${m.year}-${m.month}.csv`, rows);
        this.toast.success('Exported to CSV (Excel).');
    }

    exportPdf(): void {
        this.toast.info('Use the print dialog and choose "Save as PDF".');
        setTimeout(() => window.print(), 350);
    }

    private load(): void {
        this.loading.set(true);
        const {year, month} = this.selectedMonth();
        const user = this.auth.snapshot;

        if (!user) return;

        if (this.isChapter()) {

            const squads = (user.squads ?? []).filter(
                s => (s.chapterLead?.id ?? s.chapterLeadId) === user.id
            );
            if (squads.length === 0) {
                this.report.set(null);
                this.monthActivities.set([]);
                this.loading.set(false);
                return;
            }
            forkJoin({
                report: this.reportService.getChapterLeadReport(year, month),
                activities: forkJoin(squads.map((s) => this.activityService.getSquadActivities(s.id))),
            }).subscribe({
                next: ({report, activities}) => {
                    this.report.set(report);
                    this.monthActivities.set(filterMonth(activities.flat(), year, month));
                    this.loading.set(false);
                },
                error: () => {
                    this.toast.error('Could not load the report.');
                    this.loading.set(false);
                },
            });
        } else {

            forkJoin({
                report: this.reportService.getAllTeamsReport(year, month),
                activities: this.activityService.getAllActivities(0, 10000),
            }).subscribe({
                next: ({report, activities}) => {
                    this.report.set(report);
                    this.monthActivities.set(filterMonth(activities.content, year, month));
                    this.loading.set(false);
                },
                error: () => {
                    this.toast.error('Could not load the report.');
                    this.loading.set(false);
                },
            });
        }
    }
}