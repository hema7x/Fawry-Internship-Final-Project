import {
    ChangeDetectionStrategy,
    ChangeDetectorRef,
    Component,
    inject,
    Input,
    OnChanges,
    signal,
    SimpleChanges,
} from '@angular/core';
import {CommonModule} from '@angular/common';
import {ChartPoint} from '../../../core/utils';

export interface LineSeries {
    name: string;
    color: string;
    points: ChartPoint[];
    dashed?: boolean;
}

@Component({
    selector: 'app-line-chart',
    standalone: true,
    imports: [CommonModule],
    changeDetection: ChangeDetectionStrategy.OnPush,
    templateUrl: './line-chart.component.html',
    styleUrls: ['./line-chart.component.css'],
})
export class LineChartComponent implements OnChanges {
    @Input() series: LineSeries[] = [];
    @Input() height = 190;
    readonly hovered = signal<number | null>(null);
    readonly svgWidth = 600;
    readonly svgHeight = 150;
    readonly padX = 12;
    readonly padTop = 15;
    readonly padBottom = 15;
    chartId = Math.random().toString(36).substring(2, 9);
    private readonly cdr = inject(ChangeDetectorRef);

    get count(): number {
        return this.series[0]?.points.length ?? 0;
    }

    get labels(): string[] {
        return this.series[0]?.points.map((p) => p.label) ?? [];
    }

    get maxValue(): number {
        let max = 0;
        for (const s of this.series) {
            for (const p of s.points) {
                if (p.value > max) max = p.value;
            }
        }
        if (max <= 0) return 80;
        return Math.ceil(max / 20) * 20;
    }

    get gridLines(): { value: number; y: number }[] {
        const max = this.maxValue;
        const steps = [1, 0.75, 0.5, 0.25, 0];
        const usableH = this.svgHeight - this.padTop - this.padBottom;
        return steps.map((f) => ({
            value: Math.round(max * f),
            y: this.padTop + (1 - f) * usableH,
        }));
    }

    get width(): number {
        return this.svgWidth;
    }

    get baselineY(): number {
        return this.svgHeight - this.padBottom;
    }

    getX(index: number): number {
        const n = this.count;
        if (n <= 1) return this.svgWidth / 2;
        const usableW = this.svgWidth - this.padX * 2;
        return this.padX + (index / (n - 1)) * usableW;
    }

    getY(val: number): number {
        const usableH = this.svgHeight - this.padTop - this.padBottom;
        return this.padTop + (1 - val / this.maxValue) * usableH;
    }

    ngOnChanges(changes: SimpleChanges): void {
        if (changes['series']) {
            this.chartId = Math.random().toString(36).substring(2, 9);
            this.cdr.markForCheck();
        }
    }

    getDataPoints(points: ChartPoint[]): { x: number; y: number }[] {
        if (!points || points.length === 0) return [];
        return points.map((p, i) => {
            const rawX = this.getX(i);
            const rawY = this.getY(p.value);
            return {
                x: Number.isFinite(rawX) ? Number(rawX.toFixed(1)) : 0,
                y: Number.isFinite(rawY) ? Number(rawY.toFixed(1)) : this.baselineY,
            };
        });
    }

    getLineAndAreaPaths(points: ChartPoint[]): { linePath: string; areaPath: string } {
        if (!points || points.length === 0) return {linePath: '', areaPath: ''};

        const dataPoints = this.getDataPoints(points);
        if (dataPoints.length === 0) return {linePath: '', areaPath: ''};
        if (dataPoints.length === 1) {
            const pt = dataPoints[0];
            return {
                linePath: `M ${pt.x},${pt.y}`,
                areaPath: `M ${pt.x},${this.baselineY} L ${pt.x},${pt.y} L ${pt.x},${this.baselineY} Z`,
            };
        }

        let linePath = `M ${dataPoints[0].x},${dataPoints[0].y}`;
        for (let i = 1; i < dataPoints.length; i++) {
            const prev = dataPoints[i - 1];
            const curr = dataPoints[i];
            const cp1x = Number((prev.x + (curr.x - prev.x) / 2).toFixed(1));
            const cp1y = prev.y;
            const cp2x = Number((prev.x + (curr.x - prev.x) / 2).toFixed(1));
            const cp2y = curr.y;
            linePath += ` C ${cp1x},${cp1y} ${cp2x},${cp2y} ${curr.x},${curr.y}`;
        }

        const firstX = dataPoints[0].x;
        const lastX = dataPoints[dataPoints.length - 1].x;
        const areaPath = `${linePath} L ${lastX},${this.baselineY} L ${firstX},${this.baselineY} Z`;

        return {linePath, areaPath};
    }

    getLinePath(points: ChartPoint[]): string {
        return this.getLineAndAreaPaths(points).linePath;
    }

    getAreaPath(points: ChartPoint[]): string {
        return this.getLineAndAreaPaths(points).areaPath;
    }

    tooltipLeft(index: number): number {
        const n = this.count;
        if (n <= 1) return 50;
        const pct = (index / (n - 1)) * 100;
        return pct > 75 ? pct - 22 : pct + 2;
    }

    tooltipTop(index: number): number {
        let top = this.svgHeight;
        for (const s of this.series) {
            if (s.points[index]) {
                const y = this.getY(s.points[index].value);
                if (y < top) top = y;
            }
        }
        return Math.max(5, (top / this.svgHeight) * 100 - 8);
    }

    tooltipRows(index: number): { name: string; color: string; value: number }[] {
        return this.series.map((s) => ({
            name: s.name,
            color: s.color,
            value: s.points[index]?.value ?? 0,
        }));
    }

    onEnter(index: number): void {
        this.hovered.set(index);
    }

    onLeave(): void {
        this.hovered.set(null);
    }
}