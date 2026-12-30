import {ChangeDetectionStrategy, Component, Input, signal} from '@angular/core';
import {CHART_COLORS, ChartPoint} from '../../../core/utils';

@Component({
    selector: 'app-hbar-list',
    standalone: true,
    changeDetection: ChangeDetectionStrategy.OnPush,
    templateUrl: './hbar-list.component.html',
    styleUrls: ['./hbar-list.component.css'],
})
export class HbarListComponent {
    @Input() points: ChartPoint[] = [];
    @Input() suffix = '';
    @Input() emptyMessage = 'No data available';

    readonly hovered = signal<string | null>(null);

    get maxValue(): number {
        return Math.max(1, ...this.points.map((p) => p.value));
    }

    colorAt(index: number): string {
        return CHART_COLORS[index % CHART_COLORS.length];
    }

    widthOf(value: number): number {
        return Math.max(2, (value / this.maxValue) * 100);
    }

    percentOf(value: number): number {
        const total = this.points.reduce((s, p) => s + p.value, 0);
        if (total <= 0) return 0;
        return Math.round((value / total) * 100);
    }

    onEnter(label: string): void {
        this.hovered.set(label);
    }

    onLeave(): void {
        this.hovered.set(null);
    }
}
