import {Injectable, signal} from '@angular/core';

export interface Toast {
    id: number;
    type: 'success' | 'error' | 'info';
    message: string;
}

@Injectable({providedIn: 'root'})
export class ToastService {
    readonly toasts = signal<Toast[]>([]);
    private counter = 0;

    success(message: string, duration = 1200): void {
        this.push('success', message, duration);
    }

    error(message: string, duration = 3500): void {
        this.push('error', message, duration);
    }

    info(message: string, duration = 2500): void {
        this.push('info', message, duration);
    }

    dismiss(id: number): void {
        this.toasts.update((list) => list.filter((t) => t.id !== id));
    }

    private push(type: Toast['type'], message: string, duration = 2500): void {
        const id = ++this.counter;
        this.toasts.update((list) => [...list, {id, type, message}]);
        setTimeout(() => this.dismiss(id), duration);
    }
}
