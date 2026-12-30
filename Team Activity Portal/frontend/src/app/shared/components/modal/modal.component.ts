import {NgClass} from '@angular/common';
import {ChangeDetectionStrategy, Component, EventEmitter, Input, Output,} from '@angular/core';
import {IconComponent} from '../icon/icon.component';

@Component({
    selector: 'app-modal',
    standalone: true,
    imports: [IconComponent, NgClass],
    changeDetection: ChangeDetectionStrategy.OnPush,
    templateUrl: './modal.component.html',
    styleUrls: ['./modal.component.css'],
})
export class ModalComponent {
    @Input() title = '';
    @Input() titleIcon = '';
    @Input() width = 'max-w-lg';
    @Input() closeOnBackdrop = true;
    @Output() closed = new EventEmitter<void>();

    onBackdrop(): void {
        if (this.closeOnBackdrop) {
            this.closed.emit();
        }
    }
}
