import {ChangeDetectionStrategy, Component, Input, signal} from '@angular/core';
import {ChartPoint} from '../../../core/utils';

export interface BarSeries {
    name: string;
    color: string;
    points: ChartPoint[];
}

@Component({
    selector: 'app-bar-chart',
    standalone: true,
    changeDetection: ChangeDetectionStrategy.OnPush,
    templateUrl: './bar-chart.component.html',
})
export class BarChartComponent {
    @Input() series: BarSeries[] = [];
    @Input() height = 220;
    @Input() yLabel = '';

    readonly hovered = signal<number | null>(null);

    get maxValue(): number {
        let max = 0;
        for (const s of this.series) {
            for (const p of s.points) {
                if (p.value > max) max = p.value;
            }
        }
        if (max <= 0) return 100;
        const magnitude = Math.pow(10, Math.floor(Math.log10(max)));
        return Math.ceil(max / (magnitude / 2)) * (magnitude / 2);
    }

    get gridLines(): number[] {
        const max = this.maxValue;
        return [0, 0.25, 0.5, 0.75, 1].map((f) => Math.round(max * f));
    }

    get labelCount(): number {
        return this.series[0]?.points.length ?? 0;
    }

    get slotWidth(): number {
        return 100 / Math.max(this.labelCount, 1);
    }

    barHeight(value: number): number {
        return value > 0 ? Math.max((value / this.maxValue) * 100, 6) : 0;
    }

    getBarColor(point: ChartPoint | undefined, seriesColor: string, pointIndex: number): string {
        if (!point) return seriesColor;
        if (point.color) return point.color;
        if (this.series.length > 1) return seriesColor;

        const label = (point.label || '').toLowerCase();
        if (label.includes('invest')) return '#2563eb';
        if (label.includes('growth')) return '#10b981';
        if (label.includes('loyalt')) return '#8b5cf6';
        if (label.includes('prepaid') || label.includes('pay')) return '#f59e0b';
        if (label.includes('credit') || label.includes('card')) return '#0ea5e9';
        if (label.includes('risk') || label.includes('fraud')) return '#f43f5e';
        if (label.includes('core') || label.includes('platform')) return '#6366f1';

        const palette = ['#2563eb', '#10b981', '#8b5cf6', '#f59e0b', '#0ea5e9', '#f43f5e', '#6366f1', '#14b8a6'];
        return palette[pointIndex % palette.length];
    }

    getBarWidth(seriesCount: number): number {
        const desired = seriesCount === 1 ? this.slotWidth * 0.15 : this.slotWidth * 0.12;
        return Math.min(desired, 3.5);
    }

    getBarX(slotIndex: number, seriesIndex: number, seriesCount: number): number {
        const bw = this.getBarWidth(seriesCount);
        const slotCenter = slotIndex * this.slotWidth + this.slotWidth / 2;

        if (seriesCount === 1) {
            return slotCenter - bw / 2;
        }

        const gap = Math.min(bw * 0.2, 1);
        const totalWidth = seriesCount * bw + (seriesCount - 1) * gap;
        const startX = slotCenter - totalWidth / 2;
        return startX + seriesIndex * (bw + gap);
    }

    groupCenterX(index: number): number {
        return index * this.slotWidth + this.slotWidth / 2;
    }

    tooltipLeft(index: number): number {
        return this.groupCenterX(index);
    }

    tooltipBottom(index: number): number {
        let maxBarH = 0;
        for (const s of this.series) {
            if (s.points[index]) {
                const h = this.barHeight(s.points[index].value);
                if (h > maxBarH) maxBarH = h;
            }
        }
        return maxBarH;
    }

    tooltipRows(index: number): { name: string; color: string; value: number }[] {
        return this.series
            .map((s) => {
                const pt = s.points[index];
                const color = this.getBarColor(pt, s.color, index);
                const name = this.series.length === 1 ? pt?.label ?? s.name : s.name;
                return {name, color, value: pt?.value ?? 0};
            })
            .filter((r) => r.value > 0);
    }

    onEnter(index: number): void {
        this.hovered.set(index);
    }

    onLeave(): void {
        this.hovered.set(null);
    }
}