import {NgClass} from '@angular/common';
import {ChangeDetectionStrategy, Component, computed, inject, OnInit, signal,} from '@angular/core';
import {FormsModule} from '@angular/forms';
import {HttpErrorResponse} from '@angular/common/http';
import {forkJoin} from 'rxjs';
import {SquadService} from '../../core/services/squad.service';
import {UserService} from '../../core/services/user.service';
import {ToastService} from '../../core/services/toast.service';
import {Squad, User} from '../../core/models';
import {IconComponent} from '../../shared/components/icon/icon.component';
import {AvatarComponent} from '../../shared/components/avatar/avatar.component';
import {ModalComponent} from '../../shared/components/modal/modal.component';
import {ConfirmDialogComponent} from '../../shared/components/confirm-dialog/confirm-dialog.component';
import {EmptyStateComponent} from '../../shared/components/empty-state/empty-state.component';
import {LoadingSpinnerComponent} from '../../shared/components/loading-spinner/loading-spinner.component';

@Component({
    selector: 'app-squads',
    standalone: true,
    imports: [
        FormsModule,
        IconComponent,
        AvatarComponent,
        ModalComponent,
        ConfirmDialogComponent,
        EmptyStateComponent,
        LoadingSpinnerComponent,
        NgClass
    ],
    changeDetection: ChangeDetectionStrategy.OnPush,
    templateUrl: './squads.component.html',
})
export class SquadsComponent implements OnInit {
    readonly squads = signal<Squad[]>([]);
    readonly leaders = signal<User[]>([]);
    readonly loading = signal(true);
    readonly formOpen = signal(false);
    readonly editingSquad = signal<Squad | null>(null);
    readonly saving = signal(false);
    formName = '';
    formLeadId: number | null = null;
    readonly formError = signal('');
    readonly removeTarget = signal<Squad | null>(null);
    readonly removing = signal(false);
    readonly cardColors = [
        'bg-blue-600',
        'bg-emerald-600',
        'bg-purple-600',
        'bg-amber-500',
        'bg-rose-500',
        'bg-sky-600',
        'bg-teal-600',
        'bg-orange-500',
    ];
    readonly leaderOptions = computed(() => {
        return this.leaders().filter((u) => u.role === 'CHAPTER_LEADER' && u.state);
    });
    private readonly squadService = inject(SquadService);
    private readonly userService = inject(UserService);
    private readonly toast = inject(ToastService);

    get canSaveForm(): boolean {
        return this.formName.trim().length > 0 && !!this.formLeadId && !this.saving();
    }

    ngOnInit(): void {
        this.load();
    }

    load(): void {
        this.loading.set(true);
        forkJoin({
            squads: this.squadService.getAllSquads(),
            users: this.userService.getAllUsers(),
        }).subscribe({
            next: ({squads, users}) => {
                this.squads.set(squads);
                this.leaders.set(users);
                this.loading.set(false);
            },
            error: () => {
                this.toast.error('Could not load squads.');
                this.loading.set(false);
            },
        });
    }

    colorAt(index: number): string {
        return this.cardColors[index % this.cardColors.length];
    }

    openAdd(): void {
        this.editingSquad.set(null);
        this.formName = '';
        this.formLeadId = this.leaderOptions()[0]?.id ?? null;
        this.formError.set('');
        this.formOpen.set(true);
    }

    openEdit(squad: Squad): void {
        this.editingSquad.set(squad);
        this.formName = squad.name;
        this.formLeadId = squad.chapterLeadId;
        this.formError.set('');
        this.formOpen.set(true);
    }

    saveForm(): void {
        if (!this.canSaveForm || !this.formLeadId) return;
        this.saving.set(true);
        this.formError.set('');
        const payload = {name: this.formName.trim(), chapterLeadId: this.formLeadId};
        const editing = this.editingSquad();

        const call = editing
            ? this.squadService.updateSquad(editing.id, payload)
            : this.squadService.createSquad(payload);

        call.subscribe({
            next: () => {
                this.saving.set(false);
                this.formOpen.set(false);
                this.toast.success(editing ? 'Squad updated.' : 'Squad created.');
                this.load();
            },
            error: (err: HttpErrorResponse) => {
                this.saving.set(false);
                this.formError.set(err.error?.message ?? 'Could not save the squad.');
            },
        });
    }

    askRemove(squad: Squad): void {
        this.removeTarget.set(squad);
    }

    confirmRemove(): void {
        const squad = this.removeTarget();
        if (!squad) return;
        this.removing.set(true);
        this.squadService.deleteSquad(squad.id).subscribe({
            next: () => {
                this.removing.set(false);
                this.removeTarget.set(null);
                this.toast.success(`Squad ${squad.name} has been removed.`);
                this.squads.update((list) => list.filter((s) => s.id !== squad.id));
            },
            error: () => {
                this.removing.set(false);
                this.toast.error('Could not remove the squad.');
            },
        });
    }
}
