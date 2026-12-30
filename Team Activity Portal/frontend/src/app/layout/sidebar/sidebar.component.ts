import {ChangeDetectionStrategy, Component, EventEmitter, inject, Input, Output} from '@angular/core';
import {RouterLink, RouterLinkActive} from '@angular/router';
import {AuthService} from '../../core/services/auth.service';
import {AvatarComponent} from '../../shared/components/avatar/avatar.component';
import {IconComponent} from '../../shared/components/icon/icon.component';
import {ROLE_META} from '../../core/utils';

export interface NavItem {
    label: string;
    icon: string;
    route: string;
    exact?: boolean;
}

export interface NavSection {
    title?: string;
    items: NavItem[];
}

@Component({
    selector: 'app-sidebar',
    standalone: true,
    imports: [RouterLink, RouterLinkActive, AvatarComponent, IconComponent],
    changeDetection: ChangeDetectionStrategy.OnPush,
    templateUrl: './sidebar.component.html',
    styleUrls: ['./sidebar.component.css'],
})
export class SidebarComponent {
    @Input() open = false;
    @Input() pinned = false;
    @Input() hovered = false;
    @Output() closed = new EventEmitter<void>();
    @Output() hoverChanged = new EventEmitter<boolean>();
    @Output() pinToggled = new EventEmitter<void>();

    readonly auth = inject(AuthService);

    get roleLabel(): string {
        const role = this.auth.role();
        return role ? ROLE_META[role].label : '';
    }

    get sections(): NavSection[] {
        const role = this.auth.role();

        if (role === 'DEVELOPER') {
            return [
                {
                    items: [
                        {label: 'Dashboard', icon: 'layout-grid', route: '/dashboard'},
                        {label: 'Add Activity', icon: 'plus-circle', route: '/add-activity'},
                        {label: 'My Activities', icon: 'file-text', route: '/my-activities'},
                    ],
                },
                {
                    title: 'Reports',
                    items: [
                        {label: 'My Report', icon: 'bar-chart', route: '/my-report'},
                    ],
                },
            ];
        }

        if (role === 'CHAPTER_LEADER') {
            return [
                {
                    items: [
                        {label: 'Dashboard', icon: 'layout-grid', route: '/dashboard'},
                        {label: 'Add Activity', icon: 'plus-circle', route: '/add-activity'},
                        {label: 'Review Queue', icon: 'clipboard-check', route: '/review-queue'},
                        {label: 'Squad Activities', icon: 'layers', route: '/squad-activities'},
                    ],
                },
                {
                    title: 'Reports',
                    items: [
                        {label: 'Individual Report', icon: 'file-text', route: '/individual-report'},
                        {label: 'Squads Report', icon: 'bar-chart', route: '/squads-report'},
                    ],
                },
            ];
        }

        return [
            {
                items: [
                    {label: 'Dashboard', icon: 'layout-grid', route: '/dashboard'},
                    {label: 'Add Activity', icon: 'plus-circle', route: '/add-activity'},
                    {label: 'All Activities', icon: 'activity', route: '/all-activities'},
                    {label: 'Review Queue', icon: 'clipboard-check', route: '/review-queue'},
                ],
            },
            {
                title: 'Management',
                items: [
                    {label: 'Team Members', icon: 'users', route: '/team-members'},
                    {label: 'Squads', icon: 'layers', route: '/squads'},
                    {label: 'Activity Types', icon: 'tag', route: '/activity-types'},
                ],
            },
            {
                title: 'Reports',
                items: [
                    {label: 'Individual Report', icon: 'file-text', route: '/individual-report'},
                    {label: 'Team Report', icon: 'briefcase', route: '/team-report'},
                ],
            },
        ];
    }

    onNavClick(): void {
        if (window.innerWidth < 1024) {
            this.closed.emit();
        } else if (!this.pinned) {
            this.closed.emit();
            this.hoverChanged.emit(false);
        }
    }

    logout(): void {
        this.auth.logout();
    }
}