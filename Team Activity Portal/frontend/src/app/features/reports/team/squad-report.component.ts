import {CommonModule} from '@angular/common';
import {ChangeDetectionStrategy, Component, computed, inject, OnInit, signal,} from '@angular/core';
import {FormsModule} from '@angular/forms';
import {forkJoin} from 'rxjs';
import {AuthService} from '../../../core/services/auth.service';
import {ActivityService} from '../../../core/services/activity.service';
import {SquadService} from '../../../core/services/squad.service';
import {ReportService} from '../../../core/services/report.service';
import {ToastService} from '../../../core/services/toast.service';
import {Activity, Squad, TeamReport} from '../../../core/models';
import {IconComponent} from '../../../shared/components/icon/icon.component';
import {StatCardComponent} from '../../../shared/components/stat-card/stat-card.component';
import {LineChartComponent} from '../../../shared/components/line-chart/line-chart.component';
import {HbarListComponent} from '../../../shared/components/hbar-list/hbar-list.component';
import {BarChartComponent} from '../../../shared/components/bar-chart/bar-chart.component';
import {EmptyStateComponent} from '../../../shared/components/empty-state/empty-state.component';
import {LoadingSpinnerComponent} from '../../../shared/components/loading-spinner/loading-spinner.component';
import {StatusBadgeComponent} from '../../../shared/components/status-badge/status-badge.component';
import {AvatarComponent} from '../../../shared/components/avatar/avatar.component';
import {downloadCsv, formatDate, formatNumber, monthLabel, recentMonths} from '../../../core/utils';
import {filterMonth, pointsByDeveloper, pointsByType, weeklySeries,} from '../report-utils';

type Tab = 'overview' | 'developers' | 'table';

@Component({
    selector: 'app-squad-report',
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
        AvatarComponent,
    ],
    changeDetection: ChangeDetectionStrategy.OnPush,
    templateUrl: './squad-report.component.html',
})
export class SquadReportComponent implements OnInit {
    readonly auth = inject(AuthService);
    readonly months = recentMonths(12);
    readonly selectedMonth = signal(this.months[0]);
    readonly selectedSquadId = signal<number | null>(null);
    readonly activeTab = signal<Tab>('overview');
    readonly squads = signal<Squad[]>([]);
    readonly report = signal<TeamReport | null>(null);
    readonly monthActivities = signal<Activity[]>([]);
    readonly loading = signal(true);
    currentPage: number = 1;
    pageSize: number = 10;
    pageSizeOptions: number[] = [10, 25, 50];
    readonly Math = Math;
    readonly selectedSquad = computed(
        () => this.squads().find((s) => s.id === this.selectedSquadId()) ?? null
    );
    readonly trend = computed(() => weeklySeries(this.monthActivities()));
    readonly byType = computed(() => pointsByType(this.monthActivities()));
    readonly byDeveloper = computed(() => pointsByDeveloper(this.monthActivities()));
    readonly hasTrend = computed(() => this.trend()[0].points.some((p) => p.value > 0));
    readonly developerSeries = computed(() => [
        {name: 'Points', color: '#2563eb', points: this.byDeveloper().slice(0, 8)},
    ]);
    readonly reportTitle = computed(() => this.selectedSquad()?.name ?? 'Squad');
    formatNumber = formatNumber;
    formatDate = formatDate;
    private readonly activityService = inject(ActivityService);
    private readonly squadService = inject(SquadService);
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
        const user = this.auth.snapshot;
        if (!user) return;

        if (user.role === 'DEVELOPER') {
            const mySquads: Squad[] = (user.squads ?? []).map((s) => ({
                id: s.id,
                name: s.name,
                chapterLeadId: s.chapterLeadId ?? s.chapterLead?.id ?? 0,
                chapterLeadName: s.chapterLeadName ?? s.chapterLead?.name ?? '',
            }));
            this.squads.set(mySquads);
            this.selectedSquadId.set(mySquads[0]?.id ?? null);
            if (this.selectedSquadId() === null) {
                this.loading.set(false);
                return;
            }
            this.load();
        } else if (user.role === 'CHAPTER_LEADER') {
            const mySquads: Squad[] = (user.squads ?? [])
                .filter((s) => (s.chapterLeadId ?? s.chapterLead?.id) === user.id)
                .map((s) => ({
                    id: s.id,
                    name: s.name,
                    chapterLeadId: user.id,
                    chapterLeadName: user.name,
                }));
            this.squads.set(mySquads);
            this.selectedSquadId.set(mySquads[0]?.id ?? null);
            if (this.selectedSquadId() === null) {
                this.loading.set(false);
                return;
            }
            this.load();
        } else {
            this.squadService.getAllSquads().subscribe({
                next: (squads) => {
                    this.squads.set(squads);
                    this.selectedSquadId.set(squads[0]?.id ?? null);
                    if (this.selectedSquadId() === null) {
                        this.loading.set(false);
                        return;
                    }
                    this.load();
                },
                error: () => {
                    this.toast.error('Could not load squads.');
                    this.loading.set(false);
                },
            });
        }
    }

    onSquadChange(): void {
        this.currentPage = 1;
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

    load(): void {
        const squadId = this.selectedSquadId();
        if (!squadId) return;
        this.loading.set(true);
        const {year, month} = this.selectedMonth();

        forkJoin({
            report: this.reportService.getTeamReport(squadId, year, month),
            activities: this.activityService.getSquadActivities(squadId),
        }).subscribe({
            next: ({report, activities}) => {
                this.report.set(report);
                this.monthActivities.set(filterMonth(activities, year, month));
                this.loading.set(false);
            },
            error: () => {
                this.toast.error('Could not load the squad report.');
                this.loading.set(false);
            },
        });
    }

    exportExcel(): void {
        const m = this.selectedMonth();
        const rows: (string | number | null)[][] = [
            ['Squad Report', this.reportTitle(), monthLabel(m.year, m.month)],
            [],
            ['Date', 'Developer', 'Activity Type', 'Scope', 'Status', 'Duration (h)', 'Points'],
            ...this.monthActivities().map((a) => [
                formatDate(a.date),
                a.developerName,
                a.activityTypeName,
                a.scope,
                a.status,
                a.duration,
                a.points,
            ]),
        ];
        downloadCsv(`squad-report-${this.reportTitle()}-${m.year}-${m.month}.csv`, rows);
        this.toast.success('Exported to CSV (Excel).');
    }

    exportPdf(): void {
        this.toast.info('Use the print dialog and choose "Save as PDF".');
        setTimeout(() => window.print(), 350);
    }
}
