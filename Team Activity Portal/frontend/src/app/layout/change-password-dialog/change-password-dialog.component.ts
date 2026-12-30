import {ChangeDetectionStrategy, Component, EventEmitter, inject, Input, Output, signal} from '@angular/core';
import {FormsModule} from '@angular/forms';
import {HttpErrorResponse} from '@angular/common/http';
import {AuthService} from '../../core/services/auth.service';
import {ToastService} from '../../core/services/toast.service';
import {IconComponent} from '../../shared/components/icon/icon.component';
import {ModalComponent} from '../../shared/components/modal/modal.component';

@Component({
    selector: 'app-change-password-dialog',
    standalone: true,
    imports: [FormsModule, ModalComponent, IconComponent],
    changeDetection: ChangeDetectionStrategy.OnPush,
    templateUrl: './change-password-dialog.component.html',
})
export class ChangePasswordDialogComponent {
    readonly auth = inject(AuthService);
    @Input() visible = false;
    @Output() closed = new EventEmitter<void>();
    oldPassword = '';
    newPassword = '';
    confirmPassword = '';
    showOld = false;
    showNew = false;
    showConfirm = false;
    readonly busy = signal(false);
    readonly errorMsg = signal('');
    private readonly toast = inject(ToastService);

    get minLengthOk(): boolean {
        return this.newPassword.length >= 6;
    }

    get passwordsMatch(): boolean {
        return this.newPassword === this.confirmPassword;
    }

    get canSubmit(): boolean {
        return (
            this.oldPassword.length > 0 &&
            this.minLengthOk &&
            this.passwordsMatch &&
            !this.busy()
        );
    }

    submit(): void {
        if (!this.canSubmit || !this.auth.snapshot) return;
        this.busy.set(true);
        this.errorMsg.set('');

        this.auth
            .changePassword(this.auth.snapshot.id, {
                oldPassword: this.oldPassword,
                newPassword: this.newPassword,
            })
            .subscribe({
                next: () => {
                    this.busy.set(false);
                    this.toast.success('Password changed successfully.');
                    this.reset();
                    this.closed.emit();
                },
                error: (err: HttpErrorResponse) => {
                    this.busy.set(false);
                    this.errorMsg.set(
                        err.status === 401
                            ? 'Incorrect old password!'
                            : err.error?.message ?? 'Could not change password. Please try again.'
                    );
                },
            });
    }

    cancel(): void {
        if (!this.busy()) {
            this.reset();
            this.closed.emit();
        }
    }

    private reset(): void {
        this.oldPassword = '';
        this.newPassword = '';
        this.confirmPassword = '';
        this.showOld = false;
        this.showNew = false;
        this.showConfirm = false;
        this.errorMsg.set('');
    }
}
