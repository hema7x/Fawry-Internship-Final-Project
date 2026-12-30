import {ChangeDetectionStrategy, Component, computed, inject, OnInit, signal,} from '@angular/core';
import {FormsModule} from '@angular/forms';
import {forkJoin} from 'rxjs';
import {AuthService} from '../../../core/services/auth.service';
import {ActivityService} from '../../../core/services/activity.service';
import {ReportService} from '../../../core/services/report.service';
import {UserService} from '../../../core/services/user.service';
import {ToastService} from '../../../core/services/toast.service';
import {Activity, IndividualReport, SquadMember} from '../../../core/models';
import {IconComponent} from '../../../shared/components/icon/icon.component';
import {AvatarComponent} from '../../../shared/components/avatar/avatar.component';
import {StatCardComponent} from '../../../shared/components/stat-card/stat-card.component';
import {LineChartComponent} from '../../../shared/components/line-chart/line-chart.component';
import {HbarListComponent} from '../../../shared/components/hbar-list/hbar-list.component';
import {EmptyStateComponent} from '../../../shared/components/empty-state/empty-state.component';
import {LoadingSpinnerComponent} from '../../../shared/components/loading-spinner/loading-spinner.component';
import {StatusBadgeComponent} from '../../../shared/components/status-badge/status-badge.component';
import {downloadCsv, formatDate, formatNumber, monthLabel, recentMonths} from '../../../core/utils';
import {
    filterMonth,
    pointsByScope,
    pointsByType,
    statusBreakdown,
    summaryMetrics,
    weeklySeries,
} from '../report-utils';

@Component({
    selector: 'app-individual-report',
    standalone: true,
    imports: [
        FormsModule,
        IconComponent,
        AvatarComponent,
        StatCardComponent,
        LineChartComponent,
        HbarListComponent,
        EmptyStateComponent,
        LoadingSpinnerComponent,
        StatusBadgeComponent,
    ],
    changeDetection: ChangeDetectionStrategy.OnPush,
    templateUrl: './individual-report.component.html',
})
export class IndividualReportComponent implements OnInit {
    readonly auth = inject(AuthService);
    readonly months = recentMonths(12);
    readonly selectedMonth = signal(this.months[0]);
    readonly selectedDeveloperId = signal<number | null>(null);
    readonly report = signal<IndividualReport | null>(null);
    readonly monthActivities = signal<Activity[]>([]);
    readonly loading = signal(true);
    readonly developers = signal<SquadMember[]>([]);
    readonly showDeveloperPicker = computed(() => this.auth.role() !== 'DEVELOPER');
    readonly isSelf = computed(() => {
        const user = this.auth.snapshot;
        return !!user && this.selectedDeveloperId() === user.id;
    });
    readonly currentDeveloper = computed(
        () => this.developers().find((d) => d.id === this.selectedDeveloperId()) ?? null
    );
    readonly trend = computed(() => weeklySeries(this.monthActivities()));
    readonly byType = computed(() => pointsByType(this.monthActivities()));
    readonly byScope = computed(() => pointsByScope(this.monthActivities()));
    readonly breakdown = computed(() => statusBreakdown(this.monthActivities()));
    readonly summary = computed(() => summaryMetrics(this.monthActivities()));
    readonly scopeSeries = computed(() => [
        {name: 'Points', color: '#2563eb', points: this.byScope().slice(0, 6)},
    ]);
    readonly hasTrend = computed(() => this.trend()[0].points.some((p) => p.value > 0));
    readonly breakdownEntries = computed(() =>
        Object.entries(this.breakdown()).map(([status, count]) => ({
            status: status as Activity['status'],
            count,
        }))
    );
    readonly headerName = computed(() => {
        if (this.isSelf()) return this.auth.snapshot?.name ?? '';
        return this.currentDeveloper()?.name ?? this.report()?.developerName ?? '';
    });
    readonly headerSubtitle = computed(() =>
        `${monthLabel(this.selectedMonth().year, this.selectedMonth().month)} — Individual Report`
    );
    readonly approvedPoints = computed(() =>
        formatNumber(this.report()?.approvedPoints ?? 0)
    );
    readonly approvedHours = computed(() =>
        `${formatNumber(this.report()?.approvedHours ?? 0)}h`
    );
    formatNumber = formatNumber;
    private readonly activityService = inject(ActivityService);
    private readonly reportService = inject(ReportService);
    private readonly userService = inject(UserService);
    private readonly toast = inject(ToastService);

    getDeveloperLabel(dev: SquadMember | { id: number; name: string }): string {
        const currentUserId = this.auth.snapshot?.id;
        if (currentUserId && dev.id === currentUserId) {
            return `${dev.name} (Myself)`;
        }
        return dev.name;
    }

    ngOnInit(): void {
        const user = this.auth.snapshot;
        if (!user) return;

        if (user.role === 'DEVELOPER') {
            this.developers.set([{
                id: user.id,
                name: user.name,
                email: user.email,
                role: user.role,
            }]);
            this.selectedDeveloperId.set(user.id);
            this.load();
            return;
        }

        if (user.role === 'CHAPTER_LEADER') {
            const memberMap = new Map<number, SquadMember>();
            memberMap.set(user.id, {
                id: user.id,
                name: user.name,
                email: user.email,
                role: user.role,
            });

            for (const squad of user.squads ?? []) {
                const isLeadOfSquad = (squad.chapterLeadId ?? squad.chapterLead?.id) === user.id;
                if (isLeadOfSquad) {
                    for (const member of squad.members ?? []) {
                        if (!memberMap.has(member.id)) {
                            memberMap.set(member.id, {
                                id: member.id,
                                name: member.name,
                                email: member.email,
                                role: member.role,
                            });
                        }
                    }
                }
            }
            const members = Array.from(memberMap.values());
            this.developers.set(members);
            this.selectedDeveloperId.set(user.id);
            this.load();
            return;
        }

        this.userService.getAllUsers().subscribe({
            next: (users) => {
                const isSuperAdmin = user.role === 'SUPER_ADMIN';
                const memberMap = new Map<number, SquadMember>();

                // Add logged-in user first
                memberMap.set(user.id, {
                    id: user.id,
                    name: user.name,
                    email: user.email,
                    role: user.role,
                });

                for (const u of users) {
                    if (u.state === false) continue;
                    // Do not leak Super Admins into dropdown for Team Leaders
                    if (!isSuperAdmin && u.role === 'SUPER_ADMIN' && u.id !== user.id) {
                        continue;
                    }
                    if (!memberMap.has(u.id)) {
                        memberMap.set(u.id, {
                            id: u.id,
                            name: u.name,
                            email: u.email,
                            role: u.role,
                        });
                    }
                }

                const members = Array.from(memberMap.values());
                this.developers.set(members);
                this.selectedDeveloperId.set(user.id);
                this.load();
            },
            error: () => {
                this.toast.error('Could not load member list.');
                this.loading.set(false);
            },
        });
    }

    onDeveloperChange(): void {
        this.load();
    }

    onMonthChange(): void {
        this.load();
    }

    load(): void {
        const developerId = this.selectedDeveloperId();
        if (!developerId) return;
        this.loading.set(true);
        const {year, month} = this.selectedMonth();

        forkJoin({
            report: this.reportService.getUserReport(developerId, year, month),
            activities: this.activityService.getMyActivities(developerId),
        }).subscribe({
            next: ({report, activities}) => {
                this.report.set(report);
                this.monthActivities.set(filterMonth(activities, year, month));
                this.loading.set(false);
            },
            error: () => {
                this.toast.error('Could not load the report.');
                this.loading.set(false);
            },
        });
    }

    exportExcel(): void {
        const rows: (string | number | null)[][] = [
            ['Individual Report', this.headerName(), this.headerSubtitle()],
            [],
            ['Date', 'Activity Type', 'Scope', 'Status', 'Duration (h)', 'Points'],
            ...this.monthActivities().map((a) => [
                formatDate(a.date),
                a.activityTypeName,
                a.scope,
                a.status,
                a.duration,
                a.points,
            ]),
        ];
        const m = this.selectedMonth();
        downloadCsv(`individual-report-${this.headerName()}-${m.year}-${m.month}.csv`, rows);
        this.toast.success('Exported to CSV (Excel).');
    }

    exportPdf(): void {
        this.toast.info('Use the print dialog and choose "Save as PDF".');
        setTimeout(() => window.print(), 350);
    }
}
