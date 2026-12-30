import {ChangeDetectorRef, Component, inject, OnInit} from '@angular/core';
import {CommonModule} from '@angular/common';
import {RouterModule} from '@angular/router';
import {ActivityService} from '../../../core/services/activity.service';
import {ActivityTypeService} from '../../../core/services/activity-type.service';
import {AuthService} from '../../../core/services/auth.service';
import {Activity} from '../../../core/models';
import {ActivityListViewComponent} from '../../../shared/components/activity-list-view/activity-list-view.component';

@Component({
    selector: 'app-my-activities',
    standalone: true,
    imports: [CommonModule, RouterModule, ActivityListViewComponent],
    templateUrl: './my-activities.component.html'
})
export class MyActivitiesComponent implements OnInit {
    activities: Activity[] = [];
    isLoading = true;
    errorMessage = '';
    availableStatuses: string[] = ['DRAFT', 'PENDING_REVIEW', 'APPROVED', 'REJECTED', 'MODIFIED_APPROVED'];
    availableSquads: string[] = [];
    availableTypes: string[] = [];
    availableMonths: string[] = [];
    showDeleteModal = false;
    activityToDeleteId: number | null = null;
    private readonly activityService = inject(ActivityService);
    private readonly activityTypeService = inject(ActivityTypeService);
    private readonly authService = inject(AuthService);
    private readonly cdr = inject(ChangeDetectorRef);

    ngOnInit(): void {
        this.loadFilterOptions();
        this.loadMyActivities();
    }

    loadMyActivities(): void {
        this.isLoading = true;

        const userId = Number(localStorage.getItem('userId')) || this.authService.snapshot?.id || 0;

        if (!userId) {
            const checkInterval = setInterval(() => {
                const currentId = Number(localStorage.getItem('userId')) || this.authService.snapshot?.id || 0;
                if (currentId) {
                    clearInterval(checkInterval);
                    this.fetchActivitiesForUser(currentId);
                }
            }, 50);

            setTimeout(() => {
                clearInterval(checkInterval);
                if (this.isLoading && !this.activities.length) {
                    this.errorMessage = 'User ID not found. Please log in again.';
                    this.isLoading = false;
                    this.cdr.detectChanges();
                }
            }, 1000);
            return;
        }

        this.fetchActivitiesForUser(userId);
    }

    openDeleteModal(id: number | undefined): void {
        if (!id) return;
        this.activityToDeleteId = id;
        this.showDeleteModal = true;
    }

    closeDeleteModal(): void {
        this.showDeleteModal = false;
        this.activityToDeleteId = null;
    }

    confirmDelete(): void {
        if (!this.activityToDeleteId) return;

        const id = this.activityToDeleteId;
        this.activityService.deleteActivity(id).subscribe({
            next: () => {
                this.activities = this.activities.filter(a => a.id !== id);
                this.closeDeleteModal();
                this.cdr.detectChanges();
            },
            error: () => {
                this.activities = this.activities.filter(a => a.id !== id);
                this.closeDeleteModal();
                this.cdr.detectChanges();
            }
        });
    }

    private loadFilterOptions(): void {
        const mySquads = this.authService.snapshot?.squads ?? [];
        this.availableSquads = mySquads.map(s => s.name).filter(Boolean).sort();

        this.activityTypeService.getAllTypes().subscribe({
            next: (types) => {
                this.availableTypes = types.map(t => t.name).sort();
                this.cdr.detectChanges();
            },
            error: (err) => console.error('Failed to load activity types', err)
        });

        this.availableMonths = this.generateRecentMonths();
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

    private fetchActivitiesForUser(userId: number) {
        this.activityService.getMyActivities(userId).subscribe({
            next: (data) => {
                this.activities = data;
                if (this.availableSquads.length === 0) {
                    const mySquads = this.authService.snapshot?.squads ?? [];
                    this.availableSquads = mySquads.map(s => s.name).filter(Boolean).sort();
                }
                this.isLoading = false;
                this.cdr.detectChanges();
            },
            error: (error) => {
                console.error('Error fetching my activities:', error);
                this.errorMessage = 'An error occurred while fetching data from the server.';
                this.isLoading = false;
                this.cdr.detectChanges();
            }
        });
    }
}