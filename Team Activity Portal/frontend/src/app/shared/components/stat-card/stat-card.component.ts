import {ChangeDetectionStrategy, Component, Input} from '@angular/core';
import {IconComponent} from '../icon/icon.component';

@Component({
    selector: 'app-stat-card',
    standalone: true,
    imports: [IconComponent],
    changeDetection: ChangeDetectionStrategy.OnPush,
    templateUrl: './stat-card.component.html',
})
export class StatCardComponent {
    @Input() label = '';
    @Input() value = '0';
    @Input() sub = '';
    @Input() icon = 'clock';
    @Input() tone: 'blue' | 'green' | 'orange' | 'red' | 'purple' | 'slate' = 'blue';

    get toneClasses(): string {
        switch (this.tone) {
            case 'green':
                return 'bg-emerald-50 text-emerald-600 border border-emerald-200/50';
            case 'orange':
                return 'bg-amber-50 text-amber-600 border border-amber-200/50';
            case 'red':
                return 'bg-rose-50 text-rose-600 border border-rose-200/50';
            case 'purple':
                return 'bg-purple-50 text-purple-600 border border-purple-200/50';
            case 'slate':
                return 'bg-slate-50 text-slate-600 border border-slate-200/50';
            default:
                return 'bg-blue-50 text-blue-600 border border-blue-200/50';
        }
    }

    get valueTone(): string {
        switch (this.tone) {
            case 'blue':
                return 'text-primary-600';
            default:
                return 'text-slate-900';
        }
    }
}
