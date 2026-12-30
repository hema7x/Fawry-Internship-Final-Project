import {ChangeDetectionStrategy, Component} from '@angular/core';
import {AggregateReportComponent} from '../team-report/aggregate-report.component';

@Component({
    selector: 'app-squads-report',
    standalone: true,
    imports: [AggregateReportComponent],
    changeDetection: ChangeDetectionStrategy.OnPush,
    template: `<app-aggregate-report mode="chapter" />`,
})
export class SquadsReportComponent {
}
