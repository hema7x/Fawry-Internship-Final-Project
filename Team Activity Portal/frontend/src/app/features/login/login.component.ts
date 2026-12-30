import {ChangeDetectionStrategy, Component, computed, inject, OnInit, signal} from '@angular/core';
import {FormsModule} from '@angular/forms';
import {HttpErrorResponse} from '@angular/common/http';
import {ActivatedRoute, Router} from '@angular/router';
import {AuthService} from '../../core/services/auth.service';
import {ToastService} from '../../core/services/toast.service';
import {AvatarComponent} from '../../shared/components/avatar/avatar.component';
import {UserListEntry} from '../../core/models';
import {ROLE_META} from '../../core/utils';

@Component({
    selector: 'app-login',
    standalone: true,
    imports: [FormsModule, AvatarComponent],
    changeDetection: ChangeDetectionStrategy.OnPush,
    templateUrl: './login.component.html',
    styleUrls: ['./login.component.css'],
})
export class LoginComponent implements OnInit {
    readonly auth = inject(AuthService);
    readonly users = signal<UserListEntry[]>([]);
    readonly loading = signal(true);
    readonly loadError = signal('');
    readonly selectedEmail = signal('');
    readonly showPasswordFlag = signal(false);
    readonly signingIn = signal(false);
    readonly errorMsg = signal('');
    readonly dropdownOpen = signal(false);
    readonly ROLE_META = ROLE_META;
    passwordValue = '';
    readonly selectedUser = computed(() =>
        this.users().find((u) => u.email === this.selectedEmail()) ?? null
    );
    readonly roleMeta = computed(() => {
        const user = this.selectedUser();
        return user ? ROLE_META[user.role] : null;
    });
    private readonly toast = inject(ToastService);
    private readonly router = inject(Router);
    private readonly route = inject(ActivatedRoute);
    private readonly roleOrder: Record<string, number> = {
        SUPER_ADMIN: 0,
        TEAM_LEADER: 1,
        CHAPTER_LEADER: 2,
        DEVELOPER: 3,
    };
    readonly sortedUsers = computed(() =>
        [...this.users()].sort(
            (a, b) => (this.roleOrder[a.role] ?? 99) - (this.roleOrder[b.role] ?? 99)
        )
    );

    get canSignIn(): boolean {
        return this.selectedEmail().length > 0 && this.passwordValue.length > 0 && !this.signingIn();
    }

    ngOnInit(): void {
        this.loadAccounts();
    }

    loadAccounts(): void {
        this.loading.set(true);
        this.loadError.set('');
        this.auth.getUsersList().subscribe({
            next: (users) => {
                this.users.set(users);
                this.loading.set(false);
            },
            error: (err: HttpErrorResponse) => {
                this.loading.set(false);
                this.loadError.set(this.readErrorMessage(err));
            },
        });
    }

    selectUser(user: UserListEntry): void {
        this.selectedEmail.set(user.email);
        this.dropdownOpen.set(false);
        this.errorMsg.set('');
    }

    clearSelection(): void {
        this.selectedEmail.set('');
        this.passwordValue = '';
        this.errorMsg.set('');
    }

    togglePassword(): void {
        this.showPasswordFlag.update((v) => !v);
    }

    signIn(): void {
        if (!this.canSignIn) return;
        this.signingIn.set(true);
        this.errorMsg.set('');

        this.auth
            .login({email: this.selectedEmail(), password: this.passwordValue})
            .subscribe({
                next: () => {
                    this.completeSignIn();
                },
                error: (err: HttpErrorResponse) => {
                    this.signingIn.set(false);
                    this.errorMsg.set(this.readErrorMessage(err));
                },
            });
    }

    private completeSignIn(): void {
        this.toast.success(`Welcome back, ${this.auth.snapshot?.name ?? ''}!`, 1000);
        const returnUrl = this.route.snapshot.queryParamMap.get('returnUrl');
        void this.router.navigateByUrl(returnUrl && returnUrl !== '/login' ? returnUrl : '/dashboard');
    }

    private readErrorMessage(err: HttpErrorResponse): string {
        if (err.status === 0) {
            return (
                'Cannot reach the backend at http://localhost:8080. ' +
                'Make sure Spring Boot is running, and that CORS allows http://localhost:4200 ' +
                '(CorsConfig.java must be present in the backend).'
            );
        }

        const body = err.error;
        let serverMessage = '';
        if (typeof body === 'string') {
            serverMessage = body.trim();
        } else if (body && typeof body === 'object') {
            const b = body as Record<string, unknown>;
            serverMessage = String(b['message'] ?? b['error'] ?? '').trim();
        }

        if (serverMessage) {
            return serverMessage;
        }

        if (err.status === 401 || err.status === 400) {
            return 'Invalid email or password';
        }
        return `Sign-in failed (HTTP ${err.status}). Please try again.`;
    }
}