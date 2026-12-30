import {NgClass} from '@angular/common';
import {ChangeDetectionStrategy, Component, EventEmitter, Input, Output,} from '@angular/core';
import {IconComponent} from '../icon/icon.component';
import {ModalComponent} from '../modal/modal.component';

@Component({
    selector: 'app-confirm-dialog',
    standalone: true,
    imports: [ModalComponent, IconComponent, NgClass],
    changeDetection: ChangeDetectionStrategy.OnPush,
    templateUrl: './confirm-dialog.component.html',
})
export class ConfirmDialogComponent {
    @Input() visible = false;
    @Input() title = 'Are you sure?';
    @Input() message = '';
    @Input() confirmLabel = 'Confirm';
    @Input() cancelLabel = 'Cancel';
    @Input() tone: 'danger' | 'success' | 'primary' = 'danger';
    @Input() busy = false;
    @Output() confirmed = new EventEmitter<void>();
    @Output() cancelled = new EventEmitter<void>();

    onConfirm(): void {
        if (!this.busy) this.confirmed.emit();
    }
}
