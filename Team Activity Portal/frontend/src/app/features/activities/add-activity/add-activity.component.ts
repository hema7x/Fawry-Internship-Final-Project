import {Component, computed, inject, OnInit, signal} from '@angular/core';
import {CommonModule} from '@angular/common';
import {FormsModule} from '@angular/forms';
import {Router, RouterModule} from '@angular/router';
import {ActivityService} from '../../../core/services/activity.service';
import {ActivityTypeService} from '../../../core/services/activity-type.service';
import {SquadService} from '../../../core/services/squad.service';
import {UserService} from '../../../core/services/user.service';
import {AuthService} from '../../../core/services/auth.service';
import {ActivityPayload, User} from '../../../core/models';
import {forkJoin, of} from 'rxjs';
import {catchError} from 'rxjs/operators';

@Component({
    selector: 'app-add-activity',
    standalone: true,
    imports: [CommonModule, FormsModule, RouterModule],
    templateUrl: './add-activity.component.html',
})
export class AddActivityComponent implements OnInit {

    private static readonly MAX_PAST_DAYS = 365;
    readonly authService = inject(AuthService);
    date = signal<string>('');
    activityTypeId = signal<number | null>(null);
    squadId = signal<string>('');
    scope = signal<string>('');
    userStoryUrl = signal<string>('');
    description = signal<string>('');
    duration = signal<number>(1);
    activityTypes = signal<any[]>([]);
    allSquads = signal<any[]>([]);
    allDevelopers = signal<User[]>([]);
    selectedWeight = signal<number>(1);
    selectedTypeDescription = signal<string>('');
    isLoading = signal<boolean>(true);
    isSaving = signal<boolean>(false);
    successMessage: string = '';
    dateError = signal<string>('');
    scopeError = signal<string>('');
    descriptionError = signal<string>('');
    durationError = signal<string>('');
    squadError = signal<string>('');
    memberError = signal<string>('');
    activityTypeError = signal<string>('');
    minDate = signal<string>('');
    readonly maxDate: string = AddActivityComponent.formatLocalDate();
    isLeader = signal<boolean>(false);
    selectedDeveloperId = signal<string>('self');
    readonly isSelf = computed(() =>
        this.selectedDeveloperId() === 'self'
    );
    readonly isLeaderForSelectedSquad = computed(() => {
        const role = this.authService.role();
        if (role === 'SUPER_ADMIN' || role === 'TEAM_LEADER') {
            return true;
        }
        if (role === 'CHAPTER_LEADER') {
            const currentSquadId = Number(this.squadId());
            if (!currentSquadId) return false;
            const squad = this.allSquads().find(s => s.id === currentSquadId);
            const userId = this.authService.snapshot?.id;
            return (squad?.chapterLead?.id ?? squad?.chapterLeadId) === userId;
        }
        return false;
    });
    readonly userSquads = computed(() => {
        const role = this.authService.role();
        const userId = this.authService.snapshot?.id;

        let baseSquads: any[] = [];
        if (role === 'DEVELOPER') {
            baseSquads = this.authService.snapshot?.squads || [];
        } else if (role === 'SUPER_ADMIN' || role === 'TEAM_LEADER') {
            baseSquads = this.allSquads().length > 0
                ? this.allSquads()
                : (this.authService.snapshot?.squads || []);
        } else if (role === 'CHAPTER_LEADER') {
            const mySquads = this.authService.snapshot?.squads || [];
            const ledSquads = this.allSquads().filter(
                squad => (squad.chapterLead?.id ?? squad.chapterLeadId) === userId
            );
            const combined = [...mySquads, ...ledSquads];
            baseSquads = Array.from(new Map(combined.map(squad => [squad.id, squad])).values());
        }

        if (this.isSelf()) {
            return baseSquads;
        }

        const targetMember = this.allDevelopers().find(
            u => u.id === Number(this.selectedDeveloperId())
        );

        if (!targetMember) {
            return baseSquads;
        }

        let memberSquads = baseSquads.filter(squad => this.isUserInSquad(targetMember, squad));

        if (role === 'CHAPTER_LEADER') {
            memberSquads = memberSquads.filter(
                squad => (squad.chapterLead?.id ?? squad.chapterLeadId) === userId
            );
        }

        return memberSquads;
    });
    readonly availableMembers = computed<User[]>(() => {
        const currentSquadId = Number(this.squadId());
        const role = this.authService.role();
        const currentUser = this.authService.snapshot;
        if (!currentUser) return [];

        const selfUser: User = {
            id: currentUser.id,
            name: currentUser.name || 'Myself',
            email: currentUser.email || '',
            joinedDate: '',
            role: currentUser.role,
            state: true,
            squadIds: (currentUser.squads || []).map(s => s.id)
        };

        if (!currentSquadId || !this.isLeaderForSelectedSquad()) {
            return [selfUser];
        }

        const squad = this.allSquads().find(s => s.id === currentSquadId);
        if (!squad) {
            return [selfUser];
        }

        const squadMembers = this.allDevelopers().filter(u => {
            if (!u.state && u.state !== undefined) return false;
            return this.isUserInSquad(u, squad);
        });

        if (role === 'DEVELOPER') {
            return [selfUser];
        }

        if (role === 'CHAPTER_LEADER') {
            const devs = squadMembers.filter(u => u.id !== currentUser.id && u.role === 'DEVELOPER');
            return [selfUser, ...devs];
        }

        if (role === 'TEAM_LEADER') {
            const eligible = squadMembers.filter(u =>
                u.id !== currentUser.id &&
                (u.role === 'DEVELOPER' || u.role === 'CHAPTER_LEADER')
            );
            return [selfUser, ...eligible];
        }

        if (role === 'SUPER_ADMIN') {
            const otherMembers = squadMembers.filter(u => u.id !== currentUser.id);
            return [selfUser, ...otherMembers];
        }

        return [selfUser];
    });
    readonly eligibleDevelopers = computed(() => {
        const userId = this.authService.snapshot?.id;
        return this.availableMembers().filter(m => m.id !== userId);
    });
    private router = inject(Router);
    private activityService = inject(ActivityService);
    private activityTypeService = inject(ActivityTypeService);
    private squadService = inject(SquadService);
    private userService = inject(UserService);
    private idempotencyKey: string = crypto.randomUUID();

    get calculatedPoints(): number {
        return (this.duration() || 0) *
            (this.selectedWeight() || 0);
    }

    private static formatLocalDate(d: Date = new Date()): string {
        const year = d.getFullYear();
        const month = String(d.getMonth() + 1).padStart(2, '0');
        const day = String(d.getDate()).padStart(2, '0');
        return `${year}-${month}-${day}`;
    }

    getMemberDropdownLabel(member: User): string {
        if (member.id === this.authService.snapshot?.id) {
            return `${member.name} (Myself)`;
        }
        return member.name;
    }

    onSquadChange(newSquadId: string): void {
        this.squadId.set(newSquadId);
        this.squadError.set('');

        if (!this.isLeaderForSelectedSquad()) {
            this.selectedDeveloperId.set('self');
            return;
        }

        const available = this.availableMembers();
        const currentSelected = this.selectedDeveloperId();
        if (currentSelected !== 'self') {
            const stillValid = available.some(m => m.id === Number(currentSelected));
            if (!stillValid) {
                this.selectedDeveloperId.set('self');
            }
        }
    }

    onMemberChange(newMemberId: string): void {
        this.selectedDeveloperId.set(newMemberId);
        this.memberError.set('');

        const validSquads = this.userSquads();
        const currentSquadId = this.squadId();
        const isCurrentSquadValid = validSquads.some(s => String(s.id) === String(currentSquadId));

        if (!isCurrentSquadValid && validSquads.length > 0) {
            this.squadId.set(String(validSquads[0].id));
        }
    }

    ngOnInit(): void {
        this.setDateBounds();
        this.setupLeaderMode();
        this.loadReferenceData();
        if (!this.isLeader() && this.userSquads().length > 0 && !this.squadId()) {
            this.squadId.set(String(this.userSquads()[0].id));
        }
    }

    onDateChange(value: string): void {
        this.date.set(value);

        if (!value) {
            this.dateError.set('Date is required');
        } else if (value > this.maxDate) {
            this.dateError.set(
                'Activity date cannot be in the future'
            );
        } else if (this.minDate() && value < this.minDate()) {
            this.dateError.set(
                `Date cannot be older than ${this.minDate()}`
            );
        } else {
            this.dateError.set('');
        }
    }

    fetchActivityTypes(): void {
        this.activityTypeService.getAllTypes().subscribe({
            next: res => {
                this.activityTypes.set(res);

                if (res.length > 0) {
                    this.activityTypeId.set(res[0].id);
                    this.updateWeightAndDescription();
                }
            },
            error: err => {
                console.error(
                    'Failed to fetch activity types',
                    err
                );
            }
        });
    }

    onTypeChange(event: Event): void {
        const select = event.target as HTMLSelectElement;
        const id = Number(select.value);

        this.activityTypeId.set(id);
        this.activityTypeError.set('');
        this.updateWeightAndDescription();
    }

    onScopeChange(val: string): void {
        this.scope.set(val);
        if (val && val.trim().length > 0) {
            this.scopeError.set('');
        }
    }

    onDescriptionChange(val: string): void {
        this.description.set(val);
        if (val && val.trim().length > 0) {
            this.descriptionError.set('');
        }
    }

    onDurationChange(val: any): void {
        const num = Number(val);
        this.duration.set(num);
        if (!isNaN(num) && num >= 0.5) {
            this.durationError.set('');
        }
    }

    updateWeightAndDescription(): void {
        const selected = this.activityTypes().find(
            type => type.id === this.activityTypeId()
        );

        if (selected) {
            this.selectedWeight.set(selected.weight);

            this.selectedTypeDescription.set(
                `${selected.name} has a weight of x${selected.weight}.`
            );
        }
    }

    onSaveDraft(): void {
        this.saveActivity(false);
    }

    onSubmitForReview(): void {
        this.saveActivity(true);
    }

    private isUserInSquad(user: User | null | undefined, squad: any): boolean {
        if (!user || !squad) return false;
        const squadId = squad.id;
        const userId = user.id;

        if (user.squadIds && Array.isArray(user.squadIds) && user.squadIds.includes(squadId)) {
            return true;
        }

        if ((user as any).squads && Array.isArray((user as any).squads)) {
            if ((user as any).squads.some((s: any) => s.id === squadId)) {
                return true;
            }
        }

        if (squad.users && Array.isArray(squad.users) && squad.users.some((u: any) => u.id === userId)) {
            return true;
        }

        const leadId = squad.chapterLead?.id ?? squad.chapterLeadId;
        if (leadId === userId) {
            return true;
        }

        return false;
    }

    private setupLeaderMode(): void {
        const role = this.authService.role();

        this.isLeader.set(
            role === 'TEAM_LEADER' ||
            role === 'CHAPTER_LEADER' ||
            role === 'SUPER_ADMIN'
        );
    }

    private loadReferenceData(): void {
        this.isLoading.set(true);

        if (this.isLeader()) {
            forkJoin({
                types: this.activityTypeService.getAllTypes().pipe(
                    catchError(err => {
                        console.error('Failed to fetch activity types', err);
                        return of([]);
                    })
                ),
                squads: this.squadService.getAllSquads().pipe(
                    catchError(err => {
                        console.error('Failed to fetch squads', err);
                        return of([]);
                    })
                ),
                users: this.userService.getAllUsers().pipe(
                    catchError(err => {
                        console.error('Failed to fetch users', err);
                        return of([]);
                    })
                ),
            }).subscribe({
                next: ({types, squads, users}) => {
                    this.activityTypes.set(types);
                    if (types.length > 0 && !this.activityTypeId()) {
                        this.activityTypeId.set(types[0].id);
                        this.updateWeightAndDescription();
                    }

                    this.allSquads.set(squads);
                    if (!this.squadId() && this.userSquads().length > 0) {
                        this.squadId.set(String(this.userSquads()[0].id));
                    }

                    this.allDevelopers.set(users);
                    this.isLoading.set(false);
                },
                error: () => {
                    this.isLoading.set(false);
                }
            });
        } else {
            const userSquads = this.authService.snapshot?.squads || [];
            this.allSquads.set(userSquads);
            if (!this.squadId() && userSquads.length > 0) {
                this.squadId.set(String(userSquads[0].id));
            }

            this.activityTypeService.getAllTypes().pipe(
                catchError(err => {
                    console.error('Failed to fetch activity types', err);
                    return of([]);
                })
            ).subscribe({
                next: types => {
                    this.activityTypes.set(types);
                    if (types.length > 0 && !this.activityTypeId()) {
                        this.activityTypeId.set(types[0].id);
                        this.updateWeightAndDescription();
                    }
                    this.isLoading.set(false);
                },
                error: () => {
                    this.isLoading.set(false);
                }
            });
        }
    }

    private setDateBounds(): void {
        const today = new Date();

        const pastLimit = new Date();

        pastLimit.setDate(
            today.getDate() - AddActivityComponent.MAX_PAST_DAYS
        );

        this.minDate.set(
            this.toDateInputValue(pastLimit)
        );

        this.date.set(
            this.toDateInputValue(today)
        );
    }

    private toDateInputValue(d: Date): string {
        const year = d.getFullYear();
        const month = String(d.getMonth() + 1).padStart(2, '0');
        const day = String(d.getDate()).padStart(2, '0');

        return `${year}-${month}-${day}`;
    }

    private isDateWithinAllowedRange(dateValue: string): boolean {
        if (!dateValue) {
            return false;
        }

        return dateValue >= this.minDate() &&
            dateValue <= this.maxDate;
    }

    private resolveDeveloperId(): number {
        if (this.isSelf()) {
            return this.authService.snapshot?.id || 0;
        }

        return Number(this.selectedDeveloperId());
    }

    private validateForm(): boolean {
        let valid = true;

        this.dateError.set('');
        this.scopeError.set('');
        this.descriptionError.set('');
        this.durationError.set('');
        this.squadError.set('');
        this.memberError.set('');
        this.activityTypeError.set('');

        if (!this.date()) {
            this.dateError.set('Date is required');
            valid = false;
        } else if (this.date() > this.maxDate) {
            this.dateError.set('Activity date cannot be in the future');
            valid = false;
        } else if (this.minDate() && this.date() < this.minDate()) {
            this.dateError.set(`Date cannot be older than ${this.minDate()}`);
            valid = false;
        }

        if (!this.squadId()) {
            this.squadError.set('Squad is required');
            valid = false;
        }

        if (this.isLeaderForSelectedSquad() && !this.selectedDeveloperId()) {
            this.memberError.set('Developer/Member is required');
            valid = false;
        }

        if (!this.activityTypeId()) {
            this.activityTypeError.set('Activity type is required');
            valid = false;
        }

        if (!this.scope() || this.scope().trim().length === 0) {
            this.scopeError.set('Scope / Feature name is required and cannot be blank');
            valid = false;
        }

        if (!this.description() || this.description().trim().length === 0) {
            this.descriptionError.set('Description is required and cannot be blank');
            valid = false;
        }

        const dur = Number(this.duration());
        if (isNaN(dur) || dur < 0.5) {
            this.durationError.set('Duration must be at least 0.5 hours');
            valid = false;
        }

        return valid;
    }

    private saveActivity(submitForReview: boolean): void {

        if (this.isSaving()) {
            return;
        }

        if (!this.validateForm()) {
            return;
        }

        this.isSaving.set(true);
        this.successMessage = '';

        const payload: ActivityPayload = {
            developerId: this.resolveDeveloperId(),
            squadId: Number(this.squadId()),
            date: this.date(),
            activityTypeId: Number(this.activityTypeId()),
            scope: this.scope(),
            userStoryUrl: this.userStoryUrl().trim(),
            description: this.description(),
            duration: Number(this.duration()),
            idempotencyKey: this.idempotencyKey,
            submitForReview
        };

        this.activityService.addActivity(payload).subscribe({
            next: () => {
                this.successMessage = submitForReview
                    ? 'Activity added and submitted successfully for review!'
                    : 'Draft saved successfully!';

                const role = this.authService.role();

                let targetRoute = '/my-activities';

                if (
                    role === 'SUPER_ADMIN' ||
                    role === 'TEAM_LEADER'
                ) {
                    targetRoute = '/all-activities';
                }

                setTimeout(() => {
                    this.isSaving.set(false);
                    this.router.navigate([targetRoute]);
                }, 1200);
            },
            error: err => {
                console.error(
                    'Failed to save activity',
                    err
                );

                this.isSaving.set(false);
            }
        });
    }
}