import {ChangeDetectionStrategy, Component, Input} from '@angular/core';
import {NgClass} from '@angular/common';
import {IconComponent} from '../icon/icon.component';

@Component({
    selector: 'app-empty-state',
    standalone: true,
    imports: [IconComponent, NgClass],
    changeDetection: ChangeDetectionStrategy.OnPush,
    templateUrl: './empty-state.component.html',
})
export class EmptyStateComponent {
    @Input() icon = 'message-circle';
    @Input() title = 'Nothing here yet';
    @Input() message = '';
    @Input() size: 'sm' | 'md' | 'lg' = 'md';
}
