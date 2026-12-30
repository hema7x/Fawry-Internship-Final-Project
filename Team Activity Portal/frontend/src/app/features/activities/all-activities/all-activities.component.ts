import {ChangeDetectorRef, Component, inject, OnInit} from '@angular/core';
import {CommonModule} from '@angular/common';
import {ActivityService, PageResponse} from '../../../core/services/activity.service';
import {SquadService} from '../../../core/services/squad.service';
import {UserService} from '../../../core/services/user.service';
import {ActivityTypeService} from '../../../core/services/activity-type.service';
import {AuthService} from '../../../core/services/auth.service';
import {Activity} from '../../../core/models';
import {ActivityListViewComponent} from '../../../shared/components/activity-list-view/activity-list-view.component';

@Component({
    selector: 'app-all-activities',
    standalone: true,
    imports: [CommonModule, ActivityListViewComponent],
    templateUrl: './all-activities.component.html'
})
export class AllActivitiesComponent implements OnInit {
    readonly authService = inject(AuthService);
    activities: Activity[] = [];
    isLoading = true;
    errorMessage = '';
    availableStatuses: string[] = ['DRAFT', 'PENDING_REVIEW', 'APPROVED', 'REJECTED', 'MODIFIED_APPROVED'];
    availableSquads: string[] = [];
    availableTypes: string[] = [];
    availableMonths: string[] = [];
    availableDevelopers: string[] = [];
    private readonly activityService = inject(ActivityService);
    private readonly squadService = inject(SquadService);
    private readonly userService = inject(UserService);
    private readonly activityTypeService = inject(ActivityTypeService);
    private readonly cdr = inject(ChangeDetectorRef);

    get formattedDevelopers(): { name: string; label: string }[] {
        return this.availableDevelopers.map(dev => ({
            name: dev,
            label: this.getDeveloperLabel(dev)
        }));
    }

    ngOnInit(): void {
        this.loadFilterOptions();
        this.loadActivities();
    }

    getDeveloperLabel(dev: string): string {
        const currentName = this.authService.snapshot?.name?.trim().toLowerCase();
        const devLower = dev.trim().toLowerCase();
        const isCurrentLoggedInUser = !!currentName && devLower === currentName;

        if (isCurrentLoggedInUser) {
            return `${dev} (Myself)`;
        }
        return dev;
    }

    loadActivities(): void {
        this.isLoading = true;
        this.activityService.getAllActivities(0, 1000).subscribe({
            next: (response: PageResponse<Activity>) => {
                this.activities = response.content || [];
                this.isLoading = false;
                this.cdr.detectChanges();
            },
            error: (error) => {
                console.error('Error fetching data from server:', error);
                this.errorMessage = 'An error occurred while fetching data from the server.';
                this.isLoading = false;
                this.cdr.detectChanges();
            }
        });
    }

    private loadFilterOptions(): void {
        this.availableMonths = this.generateRecentMonths();

        this.squadService.getAllSquads().subscribe({
            next: (squads) => {
                this.availableSquads = squads.map(s => s.name).sort();
                this.cdr.detectChanges();
            },
            error: (err) => console.error('Failed to load squads', err)
        });

        this.userService.getAllUsers().subscribe({
            next: (users) => {
                this.availableDevelopers = users
                    .filter(u => u.state !== false)
                    .map(u => u.name)
                    .sort();
                this.cdr.detectChanges();
            },
            error: (err) => console.error('Failed to load users', err)
        });

        this.activityTypeService.getAllTypes().subscribe({
            next: (types) => {
                this.availableTypes = types.map(t => t.name).sort();
                this.cdr.detectChanges();
            },
            error: (err) => console.error('Failed to load activity types', err)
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
}
