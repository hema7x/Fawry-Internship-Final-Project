import {ChangeDetectionStrategy, Component, inject} from '@angular/core';
import {NgClass} from '@angular/common';
import {ToastService} from '../../../core/services/toast.service';
import {IconComponent} from '../icon/icon.component';

@Component({
    selector: 'app-toast-container',
    standalone: true,
    imports: [IconComponent, NgClass],
    changeDetection: ChangeDetectionStrategy.OnPush,
    templateUrl: './toast-container.component.html',
})
export class ToastContainerComponent {
    readonly toastService = inject(ToastService);

    iconFor(type: string): string {
        switch (type) {
            case 'success':
                return 'check-circle';
            case 'error':
                return 'x-circle';
            default:
                return 'info';
        }
    }
}
