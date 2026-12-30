import {ChangeDetectionStrategy, Component, Input} from '@angular/core';
import {ActivityStatus} from '../../../core/models';
import {STATUS_META} from '../../../core/utils';

@Component({
    selector: 'app-status-badge',
    standalone: true,
    changeDetection: ChangeDetectionStrategy.OnPush,
    templateUrl: './status-badge.component.html',
})
export class StatusBadgeComponent {
    @Input({required: true}) status!: ActivityStatus;

    get meta(): { label: string; badge: string; dot: string } {
        return STATUS_META[this.status] ?? STATUS_META['DRAFT'];
    }
}
