import {Component, computed, EventEmitter, Input, Output, signal} from '@angular/core';
import {CommonModule} from '@angular/common';
import {RouterLink} from '@angular/router';
import {FormsModule} from '@angular/forms';
import {Activity} from '../../../core/models';
import {IconComponent} from '../icon/icon.component';

export interface ActivityFilterOption {
    value: any;
    label: string;
    squadIds?: (number | string)[];
}

@Component({
    selector: 'app-activity-list-view',
    standalone: true,
    imports: [CommonModule, RouterLink, FormsModule, IconComponent],
    templateUrl: './activity-list-view.component.html'
})
export class ActivityListViewComponent {
    // Inputs
    @Input() title: string = 'Activities';
    @Input() subtitle?: string;
    @Input() errorMessage?: string;
    @Input() showMemberFilter: boolean = true;
    @Input() showDeveloperColumn: boolean = true;
    @Input() allSquadsLabel: string = 'All Squads';
    @Input() showAddButton: boolean = false;
    @Input() addButtonText: string = 'Add Activity';
    @Input() addButtonRoute: string = '/add-activity';
    @Input() showEditAction: boolean = false;
    @Input() showDeleteAction: boolean = false;
    @Input() emptyTitle: string = 'No activities found';
    @Input() emptyDescription: string = 'No activities match your current filter';
    @Output() delete = new EventEmitter<Activity>();
    // Internal reactive state
    readonly _activities = signal<Activity[]>([]);
    readonly _isLoading = signal<boolean>(false);
    readonly _availableStatuses = signal<string[]>([
        'DRAFT',
        'PENDING_REVIEW',
        'APPROVED',
        'REJECTED',
        'MODIFIED_APPROVED'
    ]);
    readonly _availableSquads = signal<any[]>([]);
    readonly _availableTypes = signal<string[]>([]);
    readonly _availableMonths = signal<string[]>([]);
    readonly _availableMembers = signal<any[]>([]);
    // Filter signals
    readonly showFilters = signal<boolean>(false);
    readonly searchQuery = signal<string>('');
    readonly selectedStatus = signal<string>('');
    readonly selectedSquadId = signal<string | number>('all');
    readonly selectedTypeId = signal<string>('all');
    readonly selectedMonth = signal<string>('all');
    readonly selectedMemberId = signal<any>('all');
    // Pagination & sorting signals
    readonly currentPage = signal<number>(1);
    readonly pageSize = signal<number>(10);
    readonly pageSizeOptions = [5, 10, 20, 30, 50];
    readonly dateSortDirection = signal<'asc' | 'desc'>('desc');
    readonly normalizedSquads = computed<ActivityFilterOption[]>(() => {
        return this._availableSquads().map(s => {
            if (typeof s === 'string') {
                return {value: s, label: s};
            }
            return {value: s.id ?? s.name, label: s.name || `Squad ${s.id}`};
        });
    });
    readonly normalizedMembers = computed<ActivityFilterOption[]>(() => {
        const squad = this.selectedSquadId();
        let members: ActivityFilterOption[] = this._availableMembers().map(m => {
            if (typeof m === 'string') {
                return {value: m, label: m};
            }
            return {
                value: m.id ?? m.name,
                label: m.label || m.name || `User ${m.id}`,
                squadIds: m.squadIds
            };
        });

        if (squad && squad !== 'all') {
            members = members.filter(m => {
                if (m.squadIds && m.squadIds.length > 0) {
                    return m.squadIds.some((sId: any) => String(sId) === String(squad));
                }
                return this._activities().some(a => {
                    const sName = (a as any).squadName || (a as any).squad?.name || (a as any).squad || '';
                    const sId = a.squadId ?? (a as any).squad?.id;
                    const matchSquad = sName === squad || String(sId) === String(squad);
                    if (!matchSquad) return false;

                    const devName = (a as any).developerName || (a as any).userName || '';
                    const devId = a.developerId ?? (a as any).userId;
                    return devName === m.value || String(devId) === String(m.value);
                });
            });
        }

        return members;
    });
    readonly hasActiveFilters = computed(() => {
        return (
            this.searchQuery().trim() !== '' ||
            (this.selectedStatus() !== '' && this.selectedStatus() !== 'all') ||
            (this.selectedSquadId() !== '' && this.selectedSquadId() !== 'all') ||
            (this.selectedTypeId() !== '' && this.selectedTypeId() !== 'all') ||
            (this.selectedMonth() !== '' && this.selectedMonth() !== 'all') ||
            (this.showMemberFilter && this.selectedMemberId() !== '' && this.selectedMemberId() !== 'all')
        );
    });
    readonly filteredActivities = computed(() => {
        let list = this._activities();

        // 1. Squad filter
        const squad = this.selectedSquadId();
        if (squad !== 'all' && squad !== '') {
            list = list.filter(a => {
                const sName = (a as any).squadName || (a as any).squad?.name || (a as any).squad || '';
                const sId = a.squadId ?? (a as any).squad?.id;
                return sName === squad || String(sId) === String(squad);
            });
        }

        // 2. Status filter
        const status = this.selectedStatus();
        if (status && status !== 'all') {
            list = list.filter(a => a.status === status);
        }

        // 3. Activity Type filter
        const type = this.selectedTypeId();
        if (type && type !== 'all') {
            list = list.filter(a => {
                const tName = (a as any).activityTypeName || (a as any).activityType?.name || '';
                const tId = (a as any).activityTypeId ?? (a as any).activityType?.id;
                return tName === type || String(tId) === String(type);
            });
        }

        // 4. Month filter
        const month = this.selectedMonth();
        if (month && month !== 'all') {
            list = list.filter(a => {
                const rawDate = a.date || (a as any).createdDate;
                return rawDate ? rawDate.startsWith(month) : false;
            });
        }

        // 5. Member filter
        if (this.showMemberFilter) {
            const member = this.selectedMemberId();
            if (member !== 'all' && member !== '') {
                list = list.filter(a => {
                    const devName = (a as any).developerName || (a as any).userName || '';
                    const devId = a.developerId ?? (a as any).userId;
                    return devName === member || String(devId) === String(member);
                });
            }
        }

        // 6. Search query
        const q = this.searchQuery().trim().toLowerCase();
        if (q) {
            list = list.filter(a => {
                const devName = (a as any).developerName || (a as any).userName || '';
                const typeName = (a as any).activityTypeName || (a as any).activityType?.name || '';
                const squadName = (a as any).squadName || (a as any).squad?.name || (a as any).squad || '';
                return (
                    devName.toLowerCase().includes(q) ||
                    typeName.toLowerCase().includes(q) ||
                    squadName.toLowerCase().includes(q) ||
                    (a.scope && a.scope.toLowerCase().includes(q)) ||
                    (a.userStoryUrl && a.userStoryUrl.toLowerCase().includes(q)) ||
                    (a.status && a.status.toLowerCase().includes(q))
                );
            });
        }

        // 7. Date sort with secondary sort by id DESC
        const sortDir = this.dateSortDirection();
        return [...list].sort((a, b) => {
            const dateA = new Date(a.date || (a as any).createdDate).getTime();
            const dateB = new Date(b.date || (b as any).createdDate).getTime();
            if (dateA !== dateB) {
                return sortDir === 'asc' ? dateA - dateB : dateB - dateA;
            }
            const idA = a.id ?? 0;
            const idB = b.id ?? 0;
            return sortDir === 'asc' ? idA - idB : idB - idA;
        });
    });
    readonly paginatedActivities = computed(() => {
        const startIndex = (this.currentPage() - 1) * this.pageSize();
        const endIndex = startIndex + this.pageSize();
        return this.filteredActivities().slice(startIndex, endIndex);
    });
    readonly totalPages = computed(() => {
        return Math.ceil(this.filteredActivities().length / this.pageSize()) || 1;
    });
    readonly pageNumbers = computed(() => {
        return Array.from({length: this.totalPages()}, (_, i) => i + 1);
    });

    @Input() set activities(val: Activity[] | null | undefined) {
        this._activities.set(val || []);
        this.currentPage.set(1);
    }

    @Input() set isLoading(val: boolean) {
        this._isLoading.set(val);
    }

    @Input() set availableStatuses(val: string[] | undefined) {
        if (val && val.length > 0) {
            this._availableStatuses.set(val);
        }
    }

    @Input() set availableSquads(val: any[] | undefined) {
        this._availableSquads.set(val || []);
    }

    @Input() set availableTypes(val: string[] | undefined) {
        this._availableTypes.set(val || []);
    }

    @Input() set availableMonths(val: string[] | undefined) {
        this._availableMonths.set(val || []);
    }

    @Input() set availableMembers(val: any[] | undefined) {
        this._availableMembers.set(val || []);
    }

    toggleFilters(): void {
        this.showFilters.update(v => !v);
    }

    sortByDate(): void {
        this.dateSortDirection.update(d => (d === 'asc' ? 'desc' : 'asc'));
        this.currentPage.set(1);
    }

    onSearch(event: any): void {
        this.searchQuery.set(event.target.value);
        this.currentPage.set(1);
    }

    clearAllFilters(): void {
        this.searchQuery.set('');
        this.selectedStatus.set('');
        this.selectedSquadId.set('all');
        this.selectedTypeId.set('all');
        this.selectedMonth.set('all');
        this.selectedMemberId.set('all');
        this.currentPage.set(1);
    }

    onSquadFilterChange(newSquadId: string | number): void {
        this.selectedSquadId.set(newSquadId);
        this.currentPage.set(1);

        const currentMember = this.selectedMemberId();
        if (currentMember !== 'all' && currentMember !== '') {
            const valid = this.normalizedMembers().some(m => String(m.value) === String(currentMember));
            if (!valid) {
                this.selectedMemberId.set('all');
            }
        }
    }

    getEndIndex(): number {
        return Math.min(
            this.currentPage() * this.pageSize(),
            this.filteredActivities().length
        );
    }

    goToPage(page: number): void {
        if (page < 1 || page > this.totalPages()) {
            return;
        }
        this.currentPage.set(page);
    }

    previousPage(): void {
        if (this.currentPage() > 1) {
            this.currentPage.update(p => p - 1);
        }
    }

    nextPage(): void {
        if (this.currentPage() < this.totalPages()) {
            this.currentPage.update(p => p + 1);
        }
    }

    changePageSize(newSize: number): void {
        this.pageSize.set(Number(newSize));
        this.currentPage.set(1);
    }

    canModify(status: string): boolean {
        return status === 'DRAFT' || status === 'PENDING_REVIEW' || status === 'REJECTED';
    }

    canDelete(status: string): boolean {
        return status === 'DRAFT';
    }

    getInitials(name: string): string {
        if (!name) return 'U';
        const parts = name.trim().split(' ');
        if (parts.length >= 2) {
            return (parts[0][0] + parts[1][0]).toUpperCase();
        }
        return name.substring(0, 2).toUpperCase();
    }

    getDeveloperName(item: Activity): string {
        return item.developerName || (item as any).userName || 'Unknown';
    }

    getActivityTypeName(item: Activity): string {
        return item.activityTypeName || (item as any).activityType?.name || 'General';
    }

    getSquadName(item: Activity): string {
        return item.squadName || (item as any).squad?.name || (item as any).squad || 'No Squad';
    }

    getDisplayInitials(item: Activity): string {
        return this.getInitials(this.getDeveloperName(item));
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

    onDelete(activity: Activity): void {
        this.delete.emit(activity);
    }
}
