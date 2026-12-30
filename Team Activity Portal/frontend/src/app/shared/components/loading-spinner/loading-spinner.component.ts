import {ChangeDetectionStrategy, Component, Input} from '@angular/core';
import {NgClass} from '@angular/common';

@Component({
    selector: 'app-loading-spinner',
    standalone: true,
    imports: [NgClass],
    changeDetection: ChangeDetectionStrategy.OnPush,
    template: `
    <div class="flex items-center justify-center" [ngClass]="pad ? 'py-16' : 'py-6'" role="status" aria-label="Loading">
      <span
        class="w-8 h-8 rounded-full border-[3px] border-slate-200 border-t-primary-600 animate-spin"
      ></span>
      @if (label) {
        <span class="ml-3 text-sm text-slate-500">{{ label }}</span>
      }
    </div>
  `,
})
export class LoadingSpinnerComponent {
    @Input() label = '';
    @Input() pad = true;
}
