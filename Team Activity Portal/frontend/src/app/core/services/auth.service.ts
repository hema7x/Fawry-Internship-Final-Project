import {HttpClient} from '@angular/common/http';
import {computed, inject, Injectable, signal} from '@angular/core';
import {Router} from '@angular/router';
import {Observable, tap} from 'rxjs';
import {environment} from '../../../environments/environment';
import {
    ChangePasswordRequest,
    CurrentUser,
    LoginRequest,
    LoginResponse,
    RegisterRequest,
    UserListEntry,
} from '../models';

const TOKEN_KEY = 'tap_token';
const USER_KEY = 'tap_user';

@Injectable({providedIn: 'root'})
export class AuthService {
    readonly isDeveloper = computed(() => this.role() === 'DEVELOPER');
    readonly isChapterLeader = computed(() => this.role() === 'CHAPTER_LEADER');
    readonly isSuperAdmin = computed(() => this.role() === 'SUPER_ADMIN');
    readonly isTeamLeader = computed(() => this.role() === 'TEAM_LEADER' || this.role() === 'SUPER_ADMIN');
    private readonly http = inject(HttpClient);
    private readonly router = inject(Router);
    private readonly base = environment.apiUrl;
    private readonly bootUser = this.restoreUser();
    private readonly currentUserSignal = signal<CurrentUser | null>(this.bootUser);
    readonly currentUser = computed(() => this.currentUserSignal());
    readonly role = computed(() => this.currentUserSignal()?.role ?? null);
    private readonly tokenSignal = signal<string | null>(this.restoreToken());
    readonly isAuthenticated = computed(() => {
        const token = this.tokenSignal();
        return token !== null && !this.isTokenExpired(token);
    });

    get token(): string | null {
        return this.tokenSignal();
    }

    get snapshot(): CurrentUser | null {
        return this.currentUserSignal();
    }

    get mySquads(): CurrentUser['squads'] {
        return this.currentUserSignal()?.squads ?? [];
    }

    getUsersList(): Observable<UserListEntry[]> {
        return this.http.get<UserListEntry[]>(`${this.base}/auth/users/list`);
    }

    login(payload: LoginRequest): Observable<LoginResponse> {
        return this.http.post<LoginResponse>(`${this.base}/auth/login`, payload).pipe(
            tap((res) => {

                const raw = (res ?? {}) as unknown as Record<string, unknown>;
                const token =
                    (raw['token'] as string) ??
                    (raw['accessToken'] as string) ??
                    (raw['jwt'] as string) ??
                    '';
                if (!token) {
                    throw new Error('Login response did not contain a token.');
                }

                const role = String(raw['role'] ?? '').replace('ROLE_', '') as CurrentUser['role'];
                const basic: CurrentUser = {
                    id: Number(raw['userId'] ?? raw['id'] ?? 0),
                    name: String(raw['name'] ?? raw['fullName'] ?? ''),
                    email: String(raw['email'] ?? payload.email),
                    role,
                    state: raw['state'] !== false,
                    joinedDate: (raw['joinedDate'] as string) ?? null,
                    squads: Array.isArray(raw['squads']) ? (raw['squads'] as CurrentUser['squads']) : [],
                };

                localStorage.setItem(TOKEN_KEY, token);
                localStorage.setItem(USER_KEY, JSON.stringify(basic));
                this.tokenSignal.set(token);
                this.currentUserSignal.set(basic);
            })
        );
    }

    loadProfile(): Observable<CurrentUser> {
        return this.http.get<CurrentUser>(`${this.base}/auth/me`).pipe(
            tap((user) => {
                const normalized: CurrentUser = {
                    ...user,
                    squads: user.squads ?? [],
                };
                this.currentUserSignal.set(normalized);
                localStorage.setItem(USER_KEY, JSON.stringify(normalized));
            })
        );
    }

    register(payload: RegisterRequest): Observable<string> {
        return this.http.post(`${this.base}/auth/register`, payload, {responseType: 'text'});
    }

    changePassword(userId: number, payload: ChangePasswordRequest): Observable<void> {
        return this.http.patch<void>(`${this.base}/user/changepassword/${userId}`, payload);
    }

    isTokenExpired(token: string | null = this.tokenSignal()): boolean {
        const tokenToVerify = token ?? this.tokenSignal();
        if (!tokenToVerify) {
            return true;
        }
        try {
            const parts = tokenToVerify.split('.');
            if (parts.length !== 3) {
                return true;
            }
            const base64Url = parts[1];
            const base64 = base64Url.replace(/-/g, '+').replace(/_/g, '/');
            const pad = base64.length % 4;
            const padded = pad ? base64 + '='.repeat(4 - pad) : base64;
            const decoded = atob(padded);
            const payload = JSON.parse(decoded);
            if (!payload || typeof payload.exp !== 'number') {
                return false;
            }
            return Date.now() >= payload.exp * 1000;
        } catch {
            return true;
        }
    }

    logout(redirect = true): void {
        this.clearStorage();
        this.tokenSignal.set(null);
        this.currentUserSignal.set(null);
        if (redirect) {
            this.router.navigate(['/login']);
        }
    }

    private clearStorage(): void {
        try {
            localStorage.removeItem(TOKEN_KEY);
            localStorage.removeItem(USER_KEY);
            sessionStorage.removeItem(TOKEN_KEY);
            sessionStorage.removeItem(USER_KEY);
        } catch {
        }
    }

    private restoreToken(): string | null {
        try {
            const token = localStorage.getItem(TOKEN_KEY) || sessionStorage.getItem(TOKEN_KEY);
            if (!token || this.isTokenExpired(token)) {
                this.clearStorage();
                return null;
            }
            return token;
        } catch {
            return null;
        }
    }

    private restoreUser(): CurrentUser | null {
        try {
            const token = localStorage.getItem(TOKEN_KEY) || sessionStorage.getItem(TOKEN_KEY);
            if (!token || this.isTokenExpired(token)) {
                this.clearStorage();
                return null;
            }
            const raw = localStorage.getItem(USER_KEY) || sessionStorage.getItem(USER_KEY);
            return raw ? (JSON.parse(raw) as CurrentUser) : null;
        } catch {
            return null;
        }
    }
}
