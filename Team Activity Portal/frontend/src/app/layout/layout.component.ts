import {ChangeDetectionStrategy, Component, computed, HostListener, inject, OnInit, signal,} from '@angular/core';
import {RouterOutlet} from '@angular/router';
import {AuthService} from '../core/services/auth.service';
import {SidebarComponent} from './sidebar/sidebar.component';
import {HeaderComponent} from './header/header.component';

@Component({
    selector: 'app-layout',
    standalone: true,
    imports: [RouterOutlet, SidebarComponent, HeaderComponent],
    changeDetection: ChangeDetectionStrategy.OnPush,
    templateUrl: './layout.component.html',
    styleUrls: ['./layout.component.css'],
})
export class LayoutComponent implements OnInit {
    readonly auth = inject(AuthService);

    isPinned = signal<boolean>(true);
    isHovered = signal<boolean>(false);

    // Sidebar is visible if pinned OR peeked via hover
    isSidebarOpen = computed(() => this.isPinned() || this.isHovered());
    readonly user = computed(() => this.auth.currentUser());

    private hoverTimer: any = null;

    ngOnInit(): void {
        if (typeof window !== 'undefined') {
            const savedPin = localStorage.getItem('sidebar_pinned');
            if (savedPin !== null) {
                this.isPinned.set(savedPin === 'true');
            }
        }
    }

    togglePin(): void {
        this.isPinned.update((prev) => {
            const nextState = !prev;
            if (typeof window !== 'undefined') {
                localStorage.setItem('sidebar_pinned', String(nextState));
            }
            return nextState;
        });
        this.isHovered.set(false);
    }

    onTriggerHover(state: boolean): void {
        if (this.isPinned()) return;

        if (this.hoverTimer) {
            clearTimeout(this.hoverTimer);
            this.hoverTimer = null;
        }

        if (state) {
            this.isHovered.set(true);
        } else {
            this.hoverTimer = setTimeout(() => {
                this.isHovered.set(false);
            }, 250);
        }
    }

    @HostListener('window:keydown', ['$event'])
    handleKeyboardShortcut(event: KeyboardEvent): void {
        if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === 'b') {
            event.preventDefault();
            this.togglePin();
        }
    }

    closeSidebar(): void {
        if (this.isPinned()) {
            this.togglePin();
        } else {
            this.isHovered.set(false);
        }
    }
}
