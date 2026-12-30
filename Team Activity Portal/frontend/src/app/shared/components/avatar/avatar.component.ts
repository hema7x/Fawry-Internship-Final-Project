import {ChangeDetectionStrategy, Component, Input} from '@angular/core';
import {NgClass} from '@angular/common';
import {avatarColor, initials} from '../../../core/utils';

@Component({
    selector: 'app-avatar',
    standalone: true,
    imports: [NgClass],
    changeDetection: ChangeDetectionStrategy.OnPush,
    templateUrl: './avatar.component.html',
})
export class AvatarComponent {
    @Input() name: string | null | undefined = '';
    @Input() size: 'sm' | 'md' | 'lg' | 'xl' = 'md';

    get initials(): string {
        return initials(this.name);
    }

    get color(): string {
        return avatarColor(this.name);
    }

    get sizeClass(): string {
        switch (this.size) {
            case 'sm':
                return 'w-7 h-7 text-[10px]';
            case 'lg':
                return 'w-11 h-11 text-sm';
            case 'xl':
                return 'w-16 h-16 text-xl';
            default:
                return 'w-9 h-9 text-xs';
        }
    }
}
