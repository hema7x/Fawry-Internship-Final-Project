import {
    ChangeDetectionStrategy,
    Component,
    ElementRef,
    EventEmitter,
    HostListener,
    inject,
    Input,
    OnDestroy,
    OnInit,
    Output,
    signal,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { NavigationEnd, Router } from '@angular/router';
import { filter } from 'rxjs/operators';
import { AuthService } from '../../core/services/auth.service';
import { NotificationService } from '../../core/services/notification.service';
import { IconComponent } from '../../shared/components/icon/icon.component';
import { AvatarComponent } from '../../shared/components/avatar/avatar.component';
import { ChangePasswordDialogComponent } from '../change-password-dialog/change-password-dialog.component';
import { Notification } from '../../core/models';

import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { environment } from '../../../environments/environment';

@Component({
    selector: 'app-header',
    standalone: true,
    imports: [CommonModule, IconComponent, AvatarComponent, ChangePasswordDialogComponent],
    changeDetection: ChangeDetectionStrategy.OnPush,
    templateUrl: './header.component.html',
    styleUrls: ['./header.component.css'],
})
export class HeaderComponent implements OnInit, OnDestroy {
    readonly auth = inject(AuthService);
    private readonly notificationService = inject(NotificationService);
    @Input() sidebarOpen = false;
    @Input() isPinned = false;
    @Input() isHovered = false;
    @Output() toggleSidebar = new EventEmitter<void>();
    @Output() hoverSidebar = new EventEmitter<boolean>();
    readonly menuOpen = signal(false);
    readonly changePasswordOpen = signal(false);
    readonly title = signal('Dashboard');

    readonly notifications = signal<Notification[]>([]);
    readonly unreadCount = signal<number>(0);
    readonly notificationsOpen = signal<boolean>(false);
    private stompClient?: Client;

    private readonly elementRef = inject(ElementRef);
    private readonly router = inject(Router);

    constructor() {
        this.router.events
            .pipe(filter((e): e is NavigationEnd => e instanceof NavigationEnd))
            .subscribe((event) => {
                this.title.set(this.deriveTitle(event.urlAfterRedirects));
            });
    }

    ngOnInit(): void {
        this.loadNotifications();
        this.connectToWebSocket();
    }

    ngOnDestroy(): void {
        void this.stompClient?.deactivate();
    }

    private loadNotifications(): void {
        this.notificationService.getMyNotifications().subscribe({
            next: (data) => this.notifications.set(data),
            error: (err) => console.error('Failed to load notifications', err),
        });

        this.notificationService.getUnreadCount().subscribe({
            next: (res) => this.unreadCount.set(res.count),
            error: (err) => console.error('Failed to load unread count', err),
        });
    }

    @HostListener('document:click', ['$event'])
    onDocumentClick(event: MouseEvent): void {
        if (!this.elementRef.nativeElement.contains(event.target as Node)) {
            this.menuOpen.set(false);
            this.notificationsOpen.set(false);
        }
    }

    private connectToWebSocket(): void {
        const userId = this.auth.snapshot?.id;
        if (!userId) {
            return;
        }

        const client = new Client({
            webSocketFactory: () => new SockJS(environment.wsUrl),
            reconnectDelay: 5000,
            beforeConnect: async () => {
                if (!this.auth.isAuthenticated()) {
                    await client.deactivate();
                    return;
                }
                client.connectHeaders = { Authorization: `Bearer ${this.auth.token}` };
            },
        });
        this.stompClient = client;

        client.onConnect = () => {
            client.subscribe(`/topic/notifications-${userId}`, (message) => {
                const newNotification: Notification = JSON.parse(message.body);
                this.notifications.update((prev) => [newNotification, ...prev]);
                this.unreadCount.update((count) => count + 1);
            });
        };

        client.activate();
    }

    toggleNotifications(): void {
        this.menuOpen.set(false);
        this.notificationsOpen.update((v) => !v);
        if (this.notificationsOpen()) {
            this.unreadCount.set(0);
        }
    }

    toggleMenu(): void {
        this.notificationsOpen.set(false);
        this.menuOpen.update((v) => !v);
    }

    openChangePassword(): void {
        this.menuOpen.set(false);
        this.changePasswordOpen.set(true);
    }

    logout(): void {
        this.menuOpen.set(false);
        this.auth.logout();
    }

    private deriveTitle(url: string): string {
        const path = url.split('?')[0];
        const segments = path.split('/').filter((s) => s.length > 0);

        if (segments.length === 0) {
            return 'Dashboard';
        }

        let last = segments[segments.length - 1];
        if (/^\d+$/.test(last) && segments.length > 1) {
            last = segments[segments.length - 2];
        }

        const routeTitle = this.readRouteDataTitle();
        if (routeTitle) {
            return routeTitle;
        }

        const formatted = last
            .replace(/[-_]+/g, ' ')
            .trim()
            .toLowerCase();
        if (formatted.length === 0) {
            return 'Dashboard';
        }
        return formatted.charAt(0).toUpperCase() + formatted.slice(1);
    }

    private readRouteDataTitle(): string | null {
        let route = this.router.routerState.root;
        while (route.firstChild) {
            route = route.firstChild;
        }
        const data = route.snapshot.data['title'];
        return typeof data === 'string' && data.length > 0 ? data : null;
    }
}