import {ChangeDetectionStrategy, Component} from '@angular/core';
import {AggregateReportComponent} from './aggregate-report.component';

@Component({
    selector: 'app-team-report',
    standalone: true,
    imports: [AggregateReportComponent],
    changeDetection: ChangeDetectionStrategy.OnPush,
    template: `<app-aggregate-report mode="team" />`,
})
export class TeamReportComponent {
}
