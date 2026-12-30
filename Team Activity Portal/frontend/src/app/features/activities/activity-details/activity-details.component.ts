import {Component, computed, inject, OnInit, signal} from '@angular/core';
import {CommonModule, Location} from '@angular/common';
import {ActivatedRoute, RouterModule} from '@angular/router';
import {ActivityService} from '../../../core/services/activity.service';
import {AuthService} from '../../../core/services/auth.service';
import {IconComponent} from '../../../shared/components/icon/icon.component';

@Component({
    selector: 'app-activity-details',
    standalone: true,
    imports: [CommonModule, RouterModule, IconComponent],
    templateUrl: './activity-details.component.html'
})
export class ActivityDetailsComponent implements OnInit {

    readonly authService = inject(AuthService);
    activity = signal<any>(null);
    activityLogs = signal<any[]>([]);
    isLoading = signal<boolean>(true);
    readonly isOwner = computed(() => {
        const act = this.activity();
        if (!act) return false;
        const currentUserId = this.authService.snapshot?.id;
        const devId = act.developerId ?? act.userId;
        return currentUserId !== undefined && devId === currentUserId;
    });
    readonly canEdit = computed(() => {
        const act = this.activity();
        if (!act) return false;
        const status = act.status?.toUpperCase();
        const isApproved = status === 'APPROVED' || status === 'MODIFIED_APPROVED';
        return this.isOwner() && !isApproved;
    });
    readonly latestReview = computed(() => {
        const act = this.activity();
        if (!act?.reviews || act.reviews.length === 0) return null;
        return act.reviews[act.reviews.length - 1];
    });
    readonly isPendingWithPreviousFeedback = computed(() => {
        const act = this.activity();
        if (!act) return false;
        const isPending = act.status === 'PENDING_REVIEW';
        const hasReviews = act.reviews && act.reviews.length > 0;
        return Boolean(isPending && hasReviews);
    });
    readonly isApproved = computed(() => {
        const act = this.activity();
        if (!act) return false;
        const status = act.status?.toUpperCase();
        return status === 'APPROVED' || status === 'MODIFIED_APPROVED';
    });
    private route = inject(ActivatedRoute);
    private activityService = inject(ActivityService);
    private location = inject(Location);

    ngOnInit(): void {
        const id = this.route.snapshot.paramMap.get('id');
        if (id) {
            this.fetchActivityDetails(Number(id));
        }
    }

    fetchActivityDetails(id: number) {
        this.activityService.getActivityById(id).subscribe({
            next: (data) => {
                this.activity.set(data);
                this.isLoading.set(false);
            },
            error: (err) => {
                console.error('Failed to load activity details', err);
                this.isLoading.set(false);
            }
        });
        this.activityService.getActivityLogs(id).subscribe({
            next: (logs) => {
                this.activityLogs.set(logs);
            },
            error: (err) => {
                console.error('Failed to load activity logs', err);
            }
        });
    }

    goBack(): void {
        this.location.back();
    }

    getStatusStyle(status: string): string {
        switch (status?.toUpperCase()) {
            case 'APPROVED':
                return 'bg-emerald-50/80 text-emerald-700 border-emerald-200/60';
            case 'PENDING_REVIEW':
                return 'bg-amber-50/80 text-amber-700 border-amber-200/60';
            case 'DRAFT':
                return 'bg-slate-100/80 text-slate-700 border-slate-200/60';
            case 'REJECTED':
                return 'bg-rose-50/80 text-rose-700 border-rose-200/60';
            case 'MODIFIED_APPROVED':
                return 'bg-indigo-50/80 text-indigo-700 border-indigo-200/60';
            default:
                return 'bg-slate-50/80 text-slate-700 border-slate-200/60';
        }
    }

    formatStatus(status: string): string {
        if (!status) return '';
        if (status === 'PENDING_REVIEW') return 'Pending Review';
        if (status === 'MODIFIED_APPROVED') return 'Modified & Approved';
        return status
            .replace(/_/g, ' ')
            .toLowerCase()
            .replace(/\b\w/g, l => l.toUpperCase());
    }

    getInitials(name: string): string {
        if (!name) return 'U';
        const parts = name.trim().split(' ');
        if (parts.length >= 2) {
            return (parts[0][0] + parts[1][0]).toUpperCase();
        }
        return name.substring(0, 2).toUpperCase();
    }

    getLogEventDetails(log: any): {
        semanticType: string;
        title: string;
        cleanDescription: string;
        comment: string | null;
        circleClass: string;
        badgeClass: string;
        iconName: string;
    } {
        const rawAction = (log.actionType || '').toUpperCase();
        const rawDesc = log.description || '';

        let semanticType = 'DEFAULT';
        let title = rawAction;
        let cleanDescription = rawDesc;
        let comment: string | null = null;
        let circleClass = 'bg-slate-100 text-slate-600 border-slate-200';
        let badgeClass = 'bg-slate-100 text-slate-700';
        let iconName = 'file-text';

        if (rawDesc.includes(': ')) {
            const splitIdx = rawDesc.indexOf(': ');
            cleanDescription = rawDesc.substring(0, splitIdx).trim();
            comment = rawDesc.substring(splitIdx + 2).trim();
        } else if (rawDesc.includes('. Comment: ')) {
            const parts = rawDesc.split('. Comment: ');
            cleanDescription = parts[0].trim();
            comment = parts[1].trim();
        }

        if (rawAction === 'CREATED') {
            semanticType = 'CREATED';
            title = 'Created';
            circleClass = 'bg-slate-100 text-slate-600 border-slate-200';
            badgeClass = 'bg-slate-100 text-slate-700';
            iconName = 'pencil';
        } else if (rawAction === 'UPDATED') {
            semanticType = 'UPDATED';
            title = 'Updated';
            circleClass = 'bg-sky-100 text-sky-600 border-sky-200';
            badgeClass = 'bg-sky-50 text-sky-700 border border-sky-200/80';
            iconName = 'pencil';
        } else if (rawAction === 'SUBMITTED') {
            semanticType = 'SUBMITTED';
            title = 'Submitted';
            circleClass = 'bg-indigo-100 text-indigo-600 border-indigo-200';
            badgeClass = 'bg-indigo-50 text-indigo-700 border border-indigo-200/80';
            iconName = 'send';
        } else if (rawAction === 'MODIFIED_APPROVED' || (rawAction === 'REVIEWED' && rawDesc.toUpperCase().includes('MODIFIED_APPROVED'))) {
            semanticType = 'MODIFIED_APPROVED';
            title = 'Modified & Approved';
            circleClass = 'bg-indigo-100 text-indigo-600 border-indigo-200';
            badgeClass = 'bg-indigo-50 text-indigo-700 border border-indigo-200/80';
            iconName = 'check';
        } else if (rawAction === 'APPROVED' || (rawAction === 'REVIEWED' && rawDesc.toUpperCase().includes('APPROVED'))) {
            semanticType = 'APPROVED';
            title = 'Approved';
            circleClass = 'bg-emerald-100 text-emerald-600 border-emerald-200';
            badgeClass = 'bg-emerald-50 text-emerald-700 border border-emerald-200/80';
            iconName = 'check';
        } else if (rawAction === 'REJECTED' || (rawAction === 'REVIEWED' && rawDesc.toUpperCase().includes('REJECTED'))) {
            semanticType = 'REJECTED';
            title = 'Rejected';
            circleClass = 'bg-rose-100 text-rose-600 border-rose-200';
            badgeClass = 'bg-rose-50 text-rose-700 border border-rose-200/80';
            iconName = 'x';
        } else if (rawAction === 'MODIFIED' || (rawAction === 'REVIEWED' && rawDesc.toUpperCase().includes('MODIFIED'))) {
            semanticType = 'MODIFIED';
            title = 'Changes Requested';
            circleClass = 'bg-amber-100 text-amber-600 border-amber-200';
            badgeClass = 'bg-amber-50 text-amber-700 border border-amber-200/80';
            iconName = 'pencil';
        }

        return {
            semanticType,
            title,
            cleanDescription,
            comment,
            circleClass,
            badgeClass,
            iconName
        };
    }
}