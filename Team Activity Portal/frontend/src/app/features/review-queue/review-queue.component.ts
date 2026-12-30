import {Component, computed, inject, OnInit, signal} from '@angular/core';
import {CommonModule} from '@angular/common';
import {FormsModule} from '@angular/forms';
import {forkJoin} from 'rxjs';
import {ActivityService} from '../../core/services/activity.service';
import {ReviewService} from '../../core/services/review.service';
import {SquadService} from '../../core/services/squad.service';
import {ActivityTypeService} from '../../core/services/activity-type.service';
import {UserService} from '../../core/services/user.service';
import {AuthService} from '../../core/services/auth.service';
import {Activity, ActivityType, ReviewAction, Squad, User} from '../../core/models';
import {Router} from "@angular/router";
import {IconComponent} from '../../shared/components/icon/icon.component';

@Component({
    selector: 'app-review-queue',
    standalone: true,
    imports: [FormsModule, CommonModule, IconComponent],
    templateUrl: './review-queue.component.html',
    styleUrl: './review-queue.component.css'
})
export class ReviewQueueComponent implements OnInit {
    pendingActivities = signal<Activity[]>([]);
    squads = signal<Squad[]>([]);
    activityTypes = signal<ActivityType[]>([]);
    developers = signal<User[]>([]);
    loading = signal<boolean>(true);
    loadError = signal<string>('');
    selectedActivityId = signal<number | null>(null);
    searchTerm = signal<string>('');
    selectedSquadId = signal<string>('all');
    selectedType = signal<string>('all');
    selectedDeveloper = signal<string>('all');
    dateSortDir = signal<'asc' | 'desc'>('desc');
    comment = signal<string>('');
    showRejectModal = signal<boolean>(false);
    rejectionReason = signal<string>('');
    submitting = signal<boolean>(false);
    actionError = signal<string>('');
    currentPage = signal<number>(1);
    pageSize = signal<number>(10);
    pageSizeOptions = [10, 20, 30];
    filteredActivities = computed(() => {
        let list = this.pendingActivities();

        const term = this.searchTerm().trim().toLowerCase();

        if (term) {
            list = list.filter(a =>
                a.developerName.toLowerCase().includes(term) ||
                a.scope.toLowerCase().includes(term) ||
                (a.userStoryUrl ?? '').toLowerCase().includes(term) ||
                (a.description ?? '').toLowerCase().includes(term)
            );
        }

        if (this.selectedSquadId() !== 'all') {
            list = list.filter(
                a => a.squadId === Number(this.selectedSquadId())
            );
        }

        if (this.selectedType() !== 'all') {
            list = list.filter(
                a => a.activityTypeId === Number(this.selectedType())
            );
        }

        if (this.selectedDeveloper() !== 'all') {
            list = list.filter(
                a => a.developerId === Number(this.selectedDeveloper())
            );
        }

        const dir = this.dateSortDir() === 'asc' ? 1 : -1;
        list = [...list].sort((a, b) => {
            const dateDiff = (new Date(a.date).getTime() - new Date(b.date).getTime()) * dir;
            if (dateDiff !== 0) {
                return dateDiff;
            }
            return ((a.id ?? 0) - (b.id ?? 0)) * dir;
        });

        return list;
    });
    paginatedActivities = computed(() => {
        const list = this.filteredActivities();

        const startIndex =
            (this.currentPage() - 1) * this.pageSize();

        const endIndex =
            startIndex + this.pageSize();

        return list.slice(startIndex, endIndex);
    });
    totalPages = computed(() => {
        return Math.max(
            1,
            Math.ceil(
                this.filteredActivities().length /
                this.pageSize()
            )
        );
    });
    pageNumbers = computed(() => {
        return Array.from(
            {length: this.totalPages()},
            (_, index) => index + 1
        );
    });
    pageStart = computed(() => {
        if (this.filteredActivities().length === 0) {
            return 0;
        }

        return (
            (this.currentPage() - 1) *
            this.pageSize()
        ) + 1;
    });
    pageEnd = computed(() => {
        return Math.min(
            this.currentPage() * this.pageSize(),
            this.filteredActivities().length
        );
    });
    selectedActivity = computed(() => {
        const id = this.selectedActivityId();

        if (id === null) {
            return undefined;
        }

        return this.pendingActivities().find(
            a => a.id === id
        );
    });
    selectedActivityType = computed(() => {
        const act = this.selectedActivity();
        if (!act) return null;
        return this.activityTypes().find(t => t.id === act.activityTypeId) ?? null;
    });
    private readonly activityService = inject(ActivityService);
    private readonly reviewService = inject(ReviewService);
    private readonly squadService = inject(SquadService);
    private readonly activityTypeService = inject(ActivityTypeService);
    private readonly userService = inject(UserService);
    private readonly authService = inject(AuthService);
    private readonly router = inject(Router);

    getDeveloperLabel(dev: User): string {
        const currentUserId = this.authService.snapshot?.id;
        if (currentUserId && dev.id === currentUserId) {
            return `${dev.name} (Myself)`;
        }
        return dev.name;
    }

    ngOnInit(): void {
        this.loadData();
    }

    loadData(): void {
        this.loading.set(true);
        this.loadError.set('');

        this.activityService.getPendingReviews().subscribe({
            next: (activities) => {
                this.pendingActivities.set(activities);
                this.currentPage.set(1);
                this.loading.set(false);
            },
            error: (err) => {
                console.error(
                    'Failed to load pending reviews',
                    err
                );

                this.loadError.set(
                    'Failed to load pending reviews'
                );

                this.loading.set(false);
            }
        });

        forkJoin({
            squads: this.squadService.getAllSquads(),
            activityTypes: this.activityTypeService.getAllTypes(),
            users: this.userService.getAllUsers()
        }).subscribe({
            next: ({squads, activityTypes, users}) => {
                if (this.authService.role() === 'CHAPTER_LEADER') {
                    const userId = this.authService.snapshot?.id;
                    const ledSquads = squads.filter(s => (s.chapterLead?.id ?? s.chapterLeadId) === userId);
                    this.squads.set(ledSquads);
                    const ledSquadIds = ledSquads.map(s => s.id);
                    const active = users.filter(u => u.state !== false);
                    this.developers.set(active.filter(u => (u.squadIds || []).some(id => ledSquadIds.includes(id))));
                } else {
                    this.squads.set(squads);
                    this.developers.set(users.filter(u => u.state !== false));
                }
                this.activityTypes.set(activityTypes);
            },
            error: (err) =>
                console.error(
                    'Failed to load filter metadata',
                    err
                )
        });
    }

    onSearchChange(value: string): void {
        this.searchTerm.set(value);
        this.currentPage.set(1);
    }

    onSquadChange(value: string): void {
        this.selectedSquadId.set(value);
        this.currentPage.set(1);
    }

    onTypeChange(value: string): void {
        this.selectedType.set(value);
        this.currentPage.set(1);
    }

    onDeveloperChange(value: string): void {
        this.selectedDeveloper.set(value);
        this.currentPage.set(1);
    }

    toggleDateSort(): void {
        this.dateSortDir.update(dir => dir === 'asc' ? 'desc' : 'asc');
        this.currentPage.set(1);
    }

    goToPage(page: number): void {
        if (
            page < 1 ||
            page > this.totalPages()
        ) {
            return;
        }

        this.currentPage.set(page);
    }

    previousPage(): void {
        if (this.currentPage() > 1) {
            this.currentPage.update(
                page => page - 1
            );
        }
    }

    nextPage(): void {
        if (this.currentPage() < this.totalPages()) {
            this.currentPage.update(
                page => page + 1
            );
        }
    }

    changePageSize(size: number): void {
        this.pageSize.set(Number(size));
        this.currentPage.set(1);
    }

    selectActivity(id: number): void {
        this.selectedActivityId.set(id);
        this.showRejectModal.set(false);
        this.comment.set('');
        this.actionError.set('');
    }

    submitReview(action: ReviewAction): void {
        const activity = this.selectedActivity();
        const reviewerId = this.authService.snapshot?.id;

        if (!activity || !reviewerId) {
            this.actionError.set(
                'Something went wrong, please log in again'
            );

            return;
        }

        this.submitting.set(true);
        this.actionError.set('');

        this.reviewService.createReview({
            action,
            activityId: activity.id,
            reviewerId,
            comment: this.comment() || undefined
        }).subscribe({
            next: () => {
                this.submitting.set(false);

                this.pendingActivities.update(
                    list =>
                        list.filter(
                            a => a.id !== activity.id
                        )
                );

                this.selectedActivityId.set(null);
                this.comment.set('');

                const totalPages =
                    Math.max(
                        1,
                        Math.ceil(
                            this.filteredActivities().length /
                            this.pageSize()
                        )
                    );

                if (
                    this.currentPage() >
                    totalPages
                ) {
                    this.currentPage.set(
                        totalPages
                    );
                }
            },
            error: (err) => {
                console.error(
                    'Review submission failed',
                    err
                );

                this.actionError.set(
                    'Failed to submit review'
                );

                this.submitting.set(false);
            }
        });
    }

    approve(): void {
        this.submitReview('APPROVED');
    }

    reject(): void {
        this.openRejectModal();
    }

    openRejectModal(): void {
        const activity = this.selectedActivity();
        if (!activity) return;
        this.rejectionReason.set('');
        this.actionError.set('');
        this.showRejectModal.set(true);
    }

    closeRejectModal(): void {
        this.showRejectModal.set(false);
        this.rejectionReason.set('');
    }

    confirmRejection(): void {
        const reason = this.rejectionReason().trim();
        if (!reason) {
            return;
        }

        const activity = this.selectedActivity();
        const reviewerId = this.authService.snapshot?.id;

        if (!activity || !reviewerId) {
            this.actionError.set(
                'Something went wrong, please log in again'
            );
            return;
        }

        this.submitting.set(true);
        this.actionError.set('');

        this.reviewService.createReview({
            action: 'REJECTED',
            activityId: activity.id,
            reviewerId,
            comment: reason
        }).subscribe({
            next: () => {
                this.submitting.set(false);
                this.showRejectModal.set(false);
                this.rejectionReason.set('');

                this.pendingActivities.update(
                    list => list.filter(a => a.id !== activity.id)
                );

                this.selectedActivityId.set(null);
                this.comment.set('');

                const totalPages = Math.max(
                    1,
                    Math.ceil(
                        this.filteredActivities().length /
                        this.pageSize()
                    )
                );

                if (this.currentPage() > totalPages) {
                    this.currentPage.set(totalPages);
                }
            },
            error: (err) => {
                console.error('Rejection submission failed', err);
                this.actionError.set('Failed to submit review');
                this.submitting.set(false);
            }
        });
    }

    modifyAndApprove(): void {
        const currentActivity = this.selectedActivity();

        if (!currentActivity) {
            return;
        }

        this.router.navigate(['/edit-activity', currentActivity.id]);
    }
}