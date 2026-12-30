import {Component, computed, inject, OnInit, signal} from '@angular/core';
import {FormsModule} from '@angular/forms';
import {ActivityTypeService} from '../../../core/services/activity-type.service';
import {ActivityType, Category} from '../../../core/models';
import {IconComponent} from '../../../shared/components/icon/icon.component';

@Component({
    selector: 'app-activity-types',
    standalone: true,
    imports: [FormsModule, IconComponent],
    templateUrl: './activity-types.component.html',
    styleUrl: './activity-types.component.css'
})
export class ActivityTypesComponent implements OnInit {
    types = signal<ActivityType[]>([]);
    loading = signal<boolean>(true);
    loadError = signal<string>('');
    showFormModal = signal<boolean>(false);
    editingTypeId = signal<number | null>(null);
    formName = signal<string>('');
    formWeight = signal<number | null>(null);
    formCategory = signal<Category>('ENGINEERING');
    saving = signal<boolean>(false);
    formError = signal<string>('');
    deleteTarget = signal<ActivityType | null>(null);
    deleting = signal<boolean>(false);
    deleteError = signal<string>('');
    maxWeight = computed(() => {
        const weights = this.types().map(t => t.weight);
        return weights.length > 0 ? Math.max(...weights) : 1;
    });
    private readonly activityTypeService = inject(ActivityTypeService);

    ngOnInit(): void {
        this.loadData();
    }

    loadData() {
        this.loading.set(true);
        this.loadError.set('');

        this.activityTypeService.getActiveTypes().subscribe({
            next: (types) => {
                this.types.set(types);
                this.loading.set(false);
            },
            error: (err) => {
                console.error('Failed to load activity types', err);
                this.loadError.set('Failed to load activity types');
                this.loading.set(false);
            }
        });
    }

    weightBarPercent(weight: number): number {
        return (weight / this.maxWeight()) * 100;
    }

    categoryLabel(category: Category): string {
        const labels: Record<Category, string> = {
            ENGINEERING: 'Engineering',
            QUALITY: 'Quality',
            ARCHITECTURE: 'Architecture',
            DEVOPS: 'DevOps',
            LEADERSHIP: 'Leadership'
        };
        return labels[category];
    }

    openAdd() {
        this.editingTypeId.set(null);
        this.formName.set('');
        this.formWeight.set(null);
        this.formCategory.set('ENGINEERING');
        this.formError.set('');
        this.showFormModal.set(true);
    }

    openEdit(type: ActivityType) {
        this.editingTypeId.set(type.id);
        this.formName.set(type.name);
        this.formWeight.set(type.weight);
        this.formCategory.set(type.category);
        this.formError.set('');
        this.showFormModal.set(true);
    }

    closeFormModal() {
        this.showFormModal.set(false);
        this.formError.set('');
    }

    submitForm() {
        if (!this.formName().trim()) {
            this.formError.set('Name is required');
            return;
        }
        if (this.formWeight() === null || this.formWeight()! <= 0) {
            this.formError.set('Weight must be a positive number');
            return;
        }

        this.saving.set(true);
        this.formError.set('');

        const payload = {
            name: this.formName().trim(),
            weight: this.formWeight()!,
            category: this.formCategory()
        };

        const editingId = this.editingTypeId();

        const request$ = editingId
            ? this.activityTypeService.updateType(editingId, payload)
            : this.activityTypeService.createType(payload);

        request$.subscribe({
            next: (result) => {
                if (editingId) {
                    this.types.update(list => list.map(t => t.id === editingId ? result : t));
                } else {
                    this.types.update(list => [...list, result]);
                }
                this.saving.set(false);
                this.closeFormModal();
            },
            error: (err) => {
                console.error('Failed to save activity type', err);
                this.formError.set('Failed to save activity type');
                this.saving.set(false);
            }
        });
    }

    openDeleteConfirm(type: ActivityType) {
        this.deleteTarget.set(type);
        this.deleteError.set('');
    }

    closeDeleteConfirm() {
        this.deleteTarget.set(null);
        this.deleteError.set('');
    }

    confirmDelete() {
        const type = this.deleteTarget();
        if (!type) return;

        this.deleting.set(true);
        this.deleteError.set('');

        this.activityTypeService.deleteType(type.id).subscribe({
            next: () => {
                this.types.update(list => list.filter(t => t.id !== type.id));
                this.deleting.set(false);
                this.closeDeleteConfirm();
            },
            error: (err) => {
                console.error('Failed to delete activity type', err);
                this.deleteError.set('Failed to delete activity type');
                this.deleting.set(false);
            }
        });
    }
}