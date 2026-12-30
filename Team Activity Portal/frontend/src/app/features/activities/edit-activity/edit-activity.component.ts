import {Component, computed, inject, OnInit, signal} from '@angular/core';
import {CommonModule} from '@angular/common';
import {FormsModule} from '@angular/forms';
import {ActivatedRoute, Router, RouterModule} from '@angular/router';
import {forkJoin} from 'rxjs';
import {ActivityService} from '../../../core/services/activity.service';
import {ActivityTypeService} from '../../../core/services/activity-type.service';
import {AuthService} from '../../../core/services/auth.service';
import {UserService} from '../../../core/services/user.service';
import {SquadService} from '../../../core/services/squad.service';
import {ReviewService} from '../../../core/services/review.service';
import {Activity, ActivityPayload, CurrentUser, User} from '../../../core/models';

@Component({
    selector: 'app-edit-activity',
    standalone: true,
    imports: [CommonModule, FormsModule, RouterModule],
    templateUrl: './edit-activity.component.html',
})
export class EditActivityComponent implements OnInit {

    readonly authService = inject(AuthService);
    activityId!: number;
    activity = signal<Activity | null>(null);
    date = signal<string>('');
    activityTypeId = signal<number | null>(null);
    squad = signal<string>('');
    scope = signal<string>('');
    userStoryUrl = signal<string>('');
    description = signal<string>('');
    duration = signal<number>(0);
    activityStatus = signal<string>('');
    reviewerComment = signal<string>('');
    errorMessage = signal<string>('');
    activityTypes = signal<any[]>([]);
    allSquads = signal<any[]>([]);
    allUsers = signal<User[]>([]);
    selectedWeight = signal<number>(1);
    selectedTypeDescription = signal<string>('');
    isLoading = signal<boolean>(true);
    successMessage: string = '';
    readonly maxDate: string = EditActivityComponent.formatLocalDate();
    dateError = signal<string>('');
    scopeError = signal<string>('');
    descriptionError = signal<string>('');
    durationError = signal<string>('');
    squadError = signal<string>('');
    activityTypeError = signal<string>('');
    readonly activityOwner = computed<User | CurrentUser | undefined>(() => {
        const act = this.activity();
        const ownerId = act?.developerId || (act as any)?.userId;
        const currentUserId = this.authService.snapshot?.id;
        if (!ownerId || ownerId === currentUserId) {
            return this.authService.snapshot ?? undefined;
        }
        return this.allUsers().find(u => u.id === ownerId);
    });
    readonly userSquads = computed(() => {
        const owner = this.activityOwner();
        const role = this.authService.role();
        const currentUserId = this.authService.snapshot?.id;
        const all = this.allSquads();
        const currentSquadId = this.activity()?.squadId;

        const systemSquads = all.length > 0
            ? all
            : (this.authService.snapshot?.squads || []);

        if (!owner) {
            return systemSquads;
        }

        const isSelf = !owner.id || owner.id === currentUserId;
        if (isSelf && role === 'DEVELOPER') {
            return this.authService.snapshot?.squads || [];
        }

        let validSquads = systemSquads.filter(squad => this.isUserInSquad(owner, squad));

        if (!isSelf && role === 'CHAPTER_LEADER') {
            validSquads = validSquads.filter(
                squad => (squad.chapterLead?.id ?? squad.chapterLeadId) === currentUserId
            );
        }

        if (currentSquadId && !validSquads.some(s => s.id === currentSquadId)) {
            const currentSquadObj = systemSquads.find(s => s.id === currentSquadId)
                || (this.activity()?.squadName ? {id: currentSquadId, name: this.activity()!.squadName} : null);
            if (currentSquadObj) {
                validSquads = [currentSquadObj, ...validSquads];
            }
        }

        return Array.from(new Map(validSquads.map(s => [s.id, s])).values());
    });
    private route = inject(ActivatedRoute);
    private router = inject(Router);
    private activityService = inject(ActivityService);
    private activityTypeService = inject(ActivityTypeService);
    private reviewService = inject(ReviewService);
    private userService = inject(UserService);
    private squadService = inject(SquadService);

    get isLeaderReviewing(): boolean {
        const role = this.authService.role();
        const isLeader = role === 'TEAM_LEADER' || role === 'CHAPTER_LEADER' || role === 'SUPER_ADMIN';
        return isLeader && this.activityStatus() === 'PENDING_REVIEW';
    }

    get calculatedPoints(): number {
        return (this.duration() || 0) * (this.selectedWeight() || 0);
    }

    private static formatLocalDate(d: Date = new Date()): string {
        const year = d.getFullYear();
        const month = String(d.getMonth() + 1).padStart(2, '0');
        const day = String(d.getDate()).padStart(2, '0');
        return `${year}-${month}-${day}`;
    }

    onDateChange(value: string): void {
        this.date.set(value);
        if (!value) {
            this.dateError.set('Date is required');
        } else if (value > this.maxDate) {
            this.dateError.set('Activity date cannot be in the future');
        } else {
            this.dateError.set('');
        }
    }

    ngOnInit(): void {
        this.route.paramMap.subscribe(params => {
            const id = params.get('id');
            if (id) {
                this.activityId = +id;
                this.loadReferenceAndActivityData();
            }
        });
    }

    loadReferenceAndActivityData(): void {
        const role = this.authService.role();
        const isLeader = role === 'TEAM_LEADER' || role === 'CHAPTER_LEADER' || role === 'SUPER_ADMIN';

        if (isLeader) {
            forkJoin({
                activityTypes: this.activityTypeService.getAllTypes(),
                allSquads: this.squadService.getAllSquads(),
                allUsers: this.userService.getAllUsers()
            }).subscribe({
                next: ({activityTypes, allSquads, allUsers}) => {
                    this.activityTypes.set(activityTypes);
                    this.allSquads.set(allSquads);
                    this.allUsers.set(allUsers);
                    this.loadActivityData();
                },
                error: (err) => {
                    console.error('Failed to fetch reference data', err);
                    this.loadActivityData();
                }
            });
        } else {
            this.activityTypeService.getAllTypes().subscribe({
                next: (activityTypes) => {
                    this.activityTypes.set(activityTypes);
                    this.allSquads.set(this.authService.snapshot?.squads || []);
                    this.allUsers.set([]);
                    this.loadActivityData();
                },
                error: (err) => {
                    console.error('Failed to fetch activity types', err);
                    this.allSquads.set(this.authService.snapshot?.squads || []);
                    this.loadActivityData();
                }
            });
        }
    }

    loadActivityData(): void {
        this.activityService.getActivityById(this.activityId).subscribe({
            next: (data) => {
                if (data.status === 'APPROVED' || data.status === 'MODIFIED_APPROVED') {
                    this.errorMessage.set('Approved activities cannot be modified');
                    setTimeout(() => this.router.navigate(['/my-activities']), 1500);
                    this.isLoading.set(false);
                    return;
                }
                this.activity.set(data);
                this.activityStatus.set(data.status);
                this.date.set(data.date);
                this.activityTypeId.set(data.activityTypeId);
                this.squad.set(data.squadId ? data.squadId.toString() : (data.squadName || ''));
                this.scope.set(data.scope);
                this.userStoryUrl.set(data.userStoryUrl || '');
                this.description.set(data.description || '');
                this.duration.set(data.duration);

                this.updateWeightAndDescription();
                this.isLoading.set(false);
            },
            error: (err) => {
                console.error('Failed to load activity details:', err);
                this.isLoading.set(false);
            }
        });
    }

    onTypeChange(event: any) {
        const id = Number(event.target.value);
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

    onSquadChange(val: string): void {
        this.squad.set(val);
        if (val) {
            this.squadError.set('');
        }
    }

    updateWeightAndDescription() {
        const selected = this.activityTypes().find(t => t.id === this.activityTypeId());
        if (selected) {
            this.selectedWeight.set(selected.weight);
            this.selectedTypeDescription.set(`${selected.name} has a weight of x${selected.weight}.`);
        }
    }

    onSaveDraft() {
        this.updateActivityData(false);
    }

    onNotifyDeveloper() {
        if (!this.validateForm()) {
            return;
        }

        this.errorMessage.set('');
        const payload: any = {
            developerId: this.activity()?.developerId || this.authService.snapshot?.id,
            squadId: Number(this.squad()),
            date: this.date(),
            activityTypeId: Number(this.activityTypeId()),
            scope: this.scope(),
            userStoryUrl: this.userStoryUrl()?.trim() || undefined,
            description: this.description(),
            duration: Number(this.duration()),
        };

        const reviewerId = Number(this.authService.currentUser()?.id || this.authService.snapshot?.id);
        if (!reviewerId) {
            this.errorMessage.set('Reviewer session invalid. Please log in again.');
            return;
        }

        const comment = this.reviewerComment()?.trim() || 'Activity modified and sent back to developer as draft.';

        this.reviewService.createReview({
            action: 'MODIFIED',
            activityId: this.activityId,
            reviewerId: reviewerId,
            comment: comment,
            modifiedDuration: Number(this.duration()),
            activityTypeId: Number(this.activityTypeId()),
            scope: this.scope(),
            description: this.description(),
            userStoryUrl: this.userStoryUrl()?.trim() || undefined,
            date: this.date()
        }).subscribe({
            next: () => {
                this.successMessage = 'Activity updated and sent back to developer as Draft!';
                setTimeout(() => this.router.navigate(['/review-queue']), 1200);
            },
            error: (err) => {
                console.error('Failed to notify developer', err);
                this.errorMessage.set(err.error?.message || 'Failed to record review decision');
            }
        });
    }

    onApproveWithModifications() {
        if (!this.validateForm()) {
            return;
        }

        this.errorMessage.set('');

        const reviewerId = Number(this.authService.currentUser()?.id || this.authService.snapshot?.id);
        if (!reviewerId) {
            this.errorMessage.set('Reviewer session invalid. Please log in again.');
            return;
        }

        const comment = this.reviewerComment()?.trim() || 'Activity modified and approved by reviewer.';

        this.reviewService.createReview({
            action: 'MODIFIED_APPROVED',
            activityId: this.activityId,
            reviewerId: reviewerId,
            comment: comment,
            modifiedDuration: Number(this.duration()),
            activityTypeId: Number(this.activityTypeId()),
            scope: this.scope(),
            description: this.description(),
            userStoryUrl: this.userStoryUrl()?.trim() || undefined,
            date: this.date()
        }).subscribe({
            next: () => {
                this.successMessage = 'Activity modified and Approved successfully!';
                setTimeout(() => this.router.navigate(['/review-queue']), 1200);
            },
            error: (err) => {
                console.error('Failed to approve activity', err);
                this.errorMessage.set(err.error?.message || 'Failed to record review approval');
            }
        });
    }

    onSubmitForReview() {
        this.updateActivityData(true);
    }

    private isUserInSquad(user: User | CurrentUser | null | undefined, squad: any): boolean {
        if (!user || !squad) return false;
        const squadId = squad.id;
        const userId = user.id;
        const u = user as any;

        if (u.squadIds && Array.isArray(u.squadIds) && u.squadIds.includes(squadId)) {
            return true;
        }

        if (u.squads && Array.isArray(u.squads)) {
            if (u.squads.some((s: any) => s.id === squadId)) {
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

    private validateDate(): boolean {
        this.dateError.set('');
        if (!this.date()) {
            this.dateError.set('Date is required');
            return false;
        }
        if (this.date() > this.maxDate) {
            this.dateError.set('Activity date cannot be in the future');
            return false;
        }
        return true;
    }

    private validateForm(): boolean {
        let valid = true;

        this.dateError.set('');
        this.scopeError.set('');
        this.descriptionError.set('');
        this.durationError.set('');
        this.squadError.set('');
        this.activityTypeError.set('');

        if (!this.validateDate()) {
            valid = false;
        }

        if (!this.squad()) {
            this.squadError.set('Squad is required');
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

    private updateActivityData(submitForReview: boolean) {
        if (!this.validateForm()) {
            return;
        }

        this.errorMessage.set('');
        const payload: Partial<ActivityPayload> = {
            developerId: this.activity()?.developerId || this.authService.snapshot?.id,
            squadId: Number(this.squad()),
            date: this.date(),
            activityTypeId: Number(this.activityTypeId()),
            scope: this.scope(),
            userStoryUrl: this.userStoryUrl().trim(),
            description: this.description(),
            duration: Number(this.duration()),
        };

        this.activityService.updateActivity(this.activityId, payload).subscribe({
            next: () => {
                if (submitForReview && this.activityStatus() !== 'PENDING_REVIEW') {
                    this.activityService.submitActivity(this.activityId).subscribe({
                        next: () => {
                            this.successMessage = 'Activity updated and submitted successfully for review!';
                            setTimeout(() => this.router.navigate(['/my-activities']), 1200);
                        },
                        error: (err) => {
                            console.error('Failed to submit activity', err);
                            this.errorMessage.set(err.error?.message || 'Failed to submit activity');
                        }
                    });
                } else {
                    this.successMessage = this.activityStatus() === 'PENDING_REVIEW'
                        ? 'Activity updated successfully!'
                        : 'Draft saved successfully!';
                    setTimeout(() => this.router.navigate(['/my-activities']), 1200);
                }
            },
            error: (err) => {
                console.error('Failed to update activity', err);
                this.errorMessage.set(err.error?.message || 'Failed to update activity');
            }
        });
    }
}
