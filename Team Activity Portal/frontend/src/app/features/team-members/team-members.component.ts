import {Component, computed, inject, OnInit, signal} from '@angular/core';
import {CommonModule} from '@angular/common';
import {FormsModule} from '@angular/forms';
import {UserService} from '../../core/services/user.service';
import {SquadService} from '../../core/services/squad.service';
import {AuthService} from '../../core/services/auth.service';
import {Role, Squad, User} from '../../core/models';
import {IconComponent} from '../../shared/components/icon/icon.component';

@Component({
    selector: 'app-team-members',
    standalone: true,
    imports: [CommonModule, FormsModule, IconComponent],
    templateUrl: './team-members.component.html',
    styleUrl: './team-members.component.css'
})
export class TeamMembersComponent implements OnInit {
    readonly authService = inject(AuthService);
    users = signal<User[]>([]);
    squads = signal<Squad[]>([]);
    loading = signal<boolean>(true);
    loadError = signal<string>('');
    searchTerm = signal<string>('');
    selectedRole = signal<string>('all');
    selectedStatus = signal<string>('all');
    currentPage = signal<number>(1);
    pageSize = signal<number>(10);
    pageSizeOptions = [10, 20, 30];
    editingUserId = signal<number | null>(null);
    editName = signal<string>('');
    editEmail = signal<string>('');
    editRole = signal<Role>('DEVELOPER');
    editSquadIds = signal<number[]>([]);
    editSquadDropdownOpen = signal<boolean>(false);
    saving = signal<boolean>(false);
    editError = signal<string>('');
    statusTargetUser = signal<User | null>(null);
    statusActionLoading = signal<boolean>(false);
    statusActionError = signal<string>('');
    showAddModal = signal<boolean>(false);
    addName = signal<string>('');
    addEmail = signal<string>('');
    addRole = signal<Role>('DEVELOPER');
    addSquadIds = signal<number[]>([]);
    addSquadDropdownOpen = signal<boolean>(false);
    adding = signal<boolean>(false);
    addError = signal<string>('');
    filteredUsers = computed(() => {
        let list = this.users().filter(u => u.role !== 'SUPER_ADMIN');

        const term = this.searchTerm().trim().toLowerCase();
        if (term) {
            list = list.filter(u =>
                u.name.toLowerCase().includes(term) ||
                u.email.toLowerCase().includes(term)
            );
        }

        if (this.selectedRole() !== 'all') {
            list = list.filter(u => u.role === this.selectedRole());
        }

        if (this.selectedStatus() !== 'all') {
            const wantActive = this.selectedStatus() === 'active';
            list = list.filter(u => u.state === wantActive);
        }

        return list;
    });
    paginatedUsers = computed(() => {
        const list = this.filteredUsers();
        const startIndex = (this.currentPage() - 1) * this.pageSize();
        return list.slice(startIndex, startIndex + this.pageSize());
    });
    totalPages = computed(() => {
        return Math.max(1, Math.ceil(this.filteredUsers().length / this.pageSize()));
    });
    pageNumbers = computed(() => {
        const total = this.totalPages();
        const current = this.currentPage();
        const windowSize = 5;
        let start = Math.max(1, current - Math.floor(windowSize / 2));
        let end = Math.min(total, start + windowSize - 1);
        start = Math.max(1, end - windowSize + 1);
        return Array.from({length: end - start + 1}, (_, index) => start + index);
    });
    pageStart = computed(() => {
        if (this.filteredUsers().length === 0) {
            return 0;
        }
        return (this.currentPage() - 1) * this.pageSize() + 1;
    });
    pageEnd = computed(() => {
        return Math.min(this.currentPage() * this.pageSize(), this.filteredUsers().length);
    });
    editSquadSummary = computed(() => {
        const map = new Map(this.squads().map(s => [s.id, s.name]));
        return this.editSquadIds().map(id => map.get(id)).filter(Boolean).join(', ');
    });
    addSquadSummary = computed(() => {
        const map = new Map(this.squads().map(s => [s.id, s.name]));
        return this.addSquadIds().map(id => map.get(id)).filter(Boolean).join(', ');
    });
    private readonly userService = inject(UserService);
    private readonly squadService = inject(SquadService);

    ngOnInit(): void {
        this.loadData();
    }

    loadData() {
        this.loading.set(true);
        this.loadError.set('');

        this.userService.getAllUsers().subscribe({
            next: (users) => {
                this.users.set(users);
                this.loading.set(false);
            },
            error: (err) => {
                console.error('Failed to load users', err);
                this.loadError.set('Failed to load team members');
                this.loading.set(false);
            }
        });

        this.squadService.getAllSquads().subscribe({
            next: (squads) => this.squads.set(squads),
            error: (err) => console.error('Failed to load squads', err)
        });
    }

    getMemberSquads(squadIds: number[] | null): Squad[] {
        if (!squadIds || squadIds.length === 0) return [];
        const map = new Map(this.squads().map(s => [s.id, s]));
        return squadIds.map(id => map.get(id)).filter((s): s is Squad => !!s);
    }

    squadNames(squadIds: number[] | null): string[] {
        return this.getMemberSquads(squadIds).map(s => s.name);
    }

    getSquadBadgeClass(member: User, squad: Squad): string {
        const base = 'squad-badge px-2.5 py-1 text-xs font-medium rounded-full inline-flex items-center';
        if (member.role === 'CHAPTER_LEADER') {
            const isLead = (squad.chapterLead?.id ?? squad.chapterLeadId) === member.id;
            if (isLead) {
                return `${base} squad-badge-chapter-lead bg-purple-100 text-purple-700 border border-purple-200`;
            }
            return `${base} squad-badge-developer bg-blue-100 text-blue-700 border border-blue-200`;
        }
        if (member.role === 'DEVELOPER') {
            return `${base} squad-badge-developer bg-blue-100 text-blue-700 border border-blue-200`;
        }
        return `${base} squad-badge-team-lead bg-amber-100 text-amber-700 border border-amber-200`;
    }

    onSearchChange(term: string): void {
        this.searchTerm.set(term);
        this.currentPage.set(1);
    }

    onRoleChange(role: string): void {
        this.selectedRole.set(role);
        this.currentPage.set(1);
    }

    onStatusChange(status: string): void {
        this.selectedStatus.set(status);
        this.currentPage.set(1);
    }

    goToPage(page: number): void {
        if (page >= 1 && page <= this.totalPages()) {
            this.currentPage.set(page);
        }
    }

    previousPage(): void {
        if (this.currentPage() > 1) {
            this.currentPage.update(page => page - 1);
        }
    }

    nextPage(): void {
        if (this.currentPage() < this.totalPages()) {
            this.currentPage.update(page => page + 1);
        }
    }

    changePageSize(size: number): void {
        this.pageSize.set(Number(size));
        this.currentPage.set(1);
    }

    initials(name: string): string {
        return name
            .split(' ')
            .map(p => p.charAt(0))
            .slice(0, 2)
            .join('')
            .toUpperCase();
    }

    openEdit(user: User) {
        this.editingUserId.set(user.id);
        this.editName.set(user.name);
        this.editEmail.set(user.email);
        this.editRole.set(user.role);
        if (user.role === 'TEAM_LEADER' || user.role === 'SUPER_ADMIN') {
            this.editSquadIds.set([]);
        } else {
            this.editSquadIds.set(user.squadIds ? [...user.squadIds] : []);
        }
        this.editSquadDropdownOpen.set(false);
        this.editError.set('');
    }

    closeEdit() {
        this.editingUserId.set(null);
        this.editError.set('');
    }

    onEditRoleChange(role: Role) {
        this.editRole.set(role);
        if (role === 'TEAM_LEADER' || role === 'SUPER_ADMIN') {
            this.editSquadIds.set([]);
            this.editSquadDropdownOpen.set(false);
        }
    }

    toggleEditSquad(squadId: number) {
        this.editSquadIds.update(ids =>
            ids.includes(squadId) ? ids.filter(id => id !== squadId) : [...ids, squadId]
        );
    }

    saveEdit() {
        const userId = this.editingUserId();
        if (!userId) return;

        if (!this.editName().trim() || !this.editEmail().trim()) {
            this.editError.set('Name and email are required');
            return;
        }

        const isLeadership = this.editRole() === 'TEAM_LEADER' || this.editRole() === 'SUPER_ADMIN';
        if (!isLeadership && this.editSquadIds().length === 0) {
            this.editError.set('Please select at least one squad');
            return;
        }

        this.saving.set(true);
        this.editError.set('');

        this.userService.updateUser(userId, {
            name: this.editName().trim(),
            email: this.editEmail().trim(),
            role: this.editRole(),
            squadIds: isLeadership ? [] : this.editSquadIds()
        }).subscribe({
            next: (updated) => {
                this.users.update(list => list.map(u => u.id === userId ? updated : u));
                this.saving.set(false);
                this.closeEdit();
            },
            error: (err) => {
                console.error('Failed to update user', err);
                this.editError.set('Failed to save changes');
                this.saving.set(false);
            }
        });
    }

    openStatusConfirm(user: User) {
        this.statusTargetUser.set(user);
        this.statusActionError.set('');
    }

    closeStatusConfirm() {
        this.statusTargetUser.set(null);
        this.statusActionError.set('');
    }

    confirmStatusChange() {
        const user = this.statusTargetUser();
        if (!user) return;

        this.statusActionLoading.set(true);
        this.statusActionError.set('');

        const action$ = user.state
            ? this.userService.deactivateUser(user.id)
            : this.userService.reactivateUser(user.id);

        action$.subscribe({
            next: () => {
                this.users.update(list =>
                    list.map(u => u.id === user.id ? {...u, state: !user.state} : u)
                );
                this.statusActionLoading.set(false);
                this.closeStatusConfirm();
            },
            error: (err) => {
                console.error('Failed to change user status', err);
                this.statusActionError.set('Failed to update status');
                this.statusActionLoading.set(false);
            }
        });
    }

    openAddModal() {
        this.showAddModal.set(true);
        this.addName.set('');
        this.addEmail.set('');
        this.addRole.set('DEVELOPER');
        this.addSquadIds.set([]);
        this.addSquadDropdownOpen.set(false);
        this.addError.set('');
    }

    closeAddModal() {
        this.showAddModal.set(false);
        this.addError.set('');
    }

    onAddRoleChange(role: Role) {
        this.addRole.set(role);
        if (role === 'TEAM_LEADER' || role === 'SUPER_ADMIN') {
            this.addSquadIds.set([]);
            this.addSquadDropdownOpen.set(false);
        }
    }

    toggleAddSquad(squadId: number) {
        this.addSquadIds.update(ids =>
            ids.includes(squadId) ? ids.filter(id => id !== squadId) : [...ids, squadId]
        );
    }

    submitAddMember() {
        if (!this.addName().trim() || !this.addEmail().trim()) {
            this.addError.set('Name and email are required');
            return;
        }

        const isLeadership = this.addRole() === 'TEAM_LEADER' || this.addRole() === 'SUPER_ADMIN';
        if (!isLeadership && this.addSquadIds().length === 0) {
            this.addError.set('Please select at least one squad');
            return;
        }

        this.adding.set(true);
        this.addError.set('');

        this.authService.register({
            name: this.addName().trim(),
            email: this.addEmail().trim(),
            role: this.addRole(),
            squadIds: isLeadership ? [] : this.addSquadIds()
        }).subscribe({
            next: () => {
                this.adding.set(false);
                this.loadData();
                this.closeAddModal();
            },
            error: (err) => {
                console.error('Failed to add member', err);
                this.addError.set('Failed to add member. Email may already be registered.');
                this.adding.set(false);
            }
        });
    }

    isActionDisabled(user: User): boolean {
        if (user.role === 'SUPER_ADMIN') return true;
        if (user.role === 'TEAM_LEADER' && !this.authService.isSuperAdmin()) return true;
        return false;
    }
}