import {Component, inject, OnInit, signal} from '@angular/core';
import {CommonModule} from '@angular/common';
import {forkJoin} from 'rxjs';

import {ActivityService} from '../../../core/services/activity.service';
import {SquadService} from '../../../core/services/squad.service';
import {ActivityTypeService} from '../../../core/services/activity-type.service';
import {UserService} from '../../../core/services/user.service';
import {AuthService} from '../../../core/services/auth.service';
import {ToastService} from '../../../core/services/toast.service';
import {Activity, ActivityStatus, User} from '../../../core/models';
import {ActivityListViewComponent} from '../../../shared/components/activity-list-view/activity-list-view.component';

const STATUS_OPTIONS: ActivityStatus[] = [
    'DRAFT',
    'PENDING_REVIEW',
    'APPROVED',
    'REJECTED',
    'MODIFIED_APPROVED'
];

export interface MemberOption {
    id: number;
    name: string;
    label: string;
    squadIds?: (number | string)[];
}

@Component({
    selector: 'app-squad-activities',
    standalone: true,
    imports: [
        CommonModule,
        ActivityListViewComponent
    ],
    templateUrl: './squad-activities.component.html'
})
export class SquadActivitiesComponent implements OnInit {

    readonly auth = inject(AuthService);
    readonly statusOptions = STATUS_OPTIONS;
    // Data signals
    readonly activities = signal<Activity[]>([]);
    readonly squads = signal<any[]>([]);
    readonly availableTypes = signal<string[]>([]);
    readonly availableMonths = signal<string[]>([]);
    readonly availableMembers = signal<MemberOption[]>([]);
    readonly isLoading = signal<boolean>(true);
    private readonly activityService = inject(ActivityService);
    private readonly squadService = inject(SquadService);
    private readonly activityTypeService = inject(ActivityTypeService);
    private readonly userService = inject(UserService);
    private readonly toast = inject(ToastService);

    ngOnInit(): void {
        this.loadFilterOptions();
        this.loadSquadsAndActivities();
    }

    private loadFilterOptions(): void {
        this.availableMonths.set(this.generateRecentMonths());

        this.activityTypeService.getAllTypes().subscribe({
            next: (types) => {
                this.availableTypes.set(types.map(t => t.name).sort());
            },
            error: (err) => {
                console.error('Failed to load activity types', err);
            }
        });
    }

    private generateRecentMonths(): string[] {
        const months: string[] = [];
        const now = new Date();
        for (let i = 0; i < 12; i++) {
            const d = new Date(now.getFullYear(), now.getMonth() - i, 1);
            const yyyy = d.getFullYear();
            const mm = String(d.getMonth() + 1).padStart(2, '0');
            months.push(`${yyyy}-${mm}`);
        }
        return months;
    }

    private loadSquadsAndActivities(): void {
        this.isLoading.set(true);

        if (this.auth.isTeamLeader()) {
            forkJoin({
                squads: this.squadService.getAllSquads(),
                users: this.userService.getAllUsers()
            }).subscribe({
                next: ({squads, users}) => {
                    this.squads.set(squads);
                    this.buildAvailableMembers(users, squads);

                    if (squads.length === 0) {
                        this.isLoading.set(false);
                        return;
                    }
                    this.loadActivities(squads);
                },
                error: () => {
                    this.toast.error('Could not load squads.');
                    this.isLoading.set(false);
                }
            });
        } else {
            const currentUserId = this.auth.snapshot?.id;
            const ledSquads = (this.auth.snapshot?.squads ?? []).filter(
                s => (s.chapterLead?.id ?? s.chapterLeadId) === currentUserId
            );
            this.squads.set(ledSquads);

            if (ledSquads.length === 0) {
                this.isLoading.set(false);
                return;
            }

            this.userService.getAllUsers().subscribe({
                next: (users) => {
                    this.buildAvailableMembers(users, ledSquads);
                },
                error: (err) => {
                    console.error('Failed to load users for filter options', err);
                    this.buildAvailableMembers([], ledSquads);
                }
            });

            this.loadActivities(ledSquads);
        }
    }

    private buildAvailableMembers(allUsers: User[], accessibleSquads: any[]): void {
        const currentUser = this.auth.snapshot;
        const currentUserId = currentUser?.id;
        const memberMap = new Map<number, MemberOption>();

        // 1. Current user as (Myself)
        if (currentUser && currentUserId) {
            memberMap.set(currentUserId, {
                id: currentUserId,
                name: currentUser.name,
                label: `${currentUser.name} (Myself)`,
                squadIds: (currentUser.squads ?? []).map(s => s.id)
            });
        }

        const accessibleSquadIds = new Set(accessibleSquads.map(s => Number(s.id)));

        // 2. Add members from led/accessible squads
        for (const u of allUsers) {
            if (u.state === false) continue;
            if (u.id === currentUserId) continue;

            const inAccessibleSquad = (u.squadIds ?? []).some(id => accessibleSquadIds.has(Number(id)));

            if (this.auth.isTeamLeader()) {
                if (inAccessibleSquad || accessibleSquadIds.size === 0) {
                    memberMap.set(u.id, {
                        id: u.id,
                        name: u.name,
                        label: u.name,
                        squadIds: (u.squadIds ?? []).map(Number)
                    });
                }
            } else if (this.auth.isChapterLeader()) {
                // For Chapter Leader: developers belonging to the user's led squads
                if (u.role === 'DEVELOPER' && inAccessibleSquad) {
                    memberMap.set(u.id, {
                        id: u.id,
                        name: u.name,
                        label: u.name,
                        squadIds: (u.squadIds ?? []).map(Number)
                    });
                }
            }
        }

        // Fallback: check squad.members from snapshot if any users weren't in user/viewall
        if (this.auth.isChapterLeader()) {
            for (const s of (this.auth.snapshot?.squads ?? [])) {
                if ((s.chapterLead?.id ?? s.chapterLeadId) === currentUserId) {
                    for (const m of (s.members ?? [])) {
                        if (m.id !== currentUserId && m.role === 'DEVELOPER' && !memberMap.has(m.id)) {
                            memberMap.set(m.id, {
                                id: m.id,
                                name: m.name,
                                label: m.name,
                                squadIds: [s.id]
                            });
                        }
                    }
                }
            }
        }

        this.availableMembers.set(Array.from(memberMap.values()));
    }

    private loadActivities(squadsToLoad: any[]): void {
        this.isLoading.set(true);

        forkJoin(
            squadsToLoad.map(s => this.activityService.getSquadActivities(s.id))
        ).subscribe({
            next: (results) => {
                const merged = results.flat();
                this.activities.set(merged);
                this.isLoading.set(false);
            },
            error: () => {
                this.toast.error('Could not load squad activities.');
                this.isLoading.set(false);
            }
        });
    }
}