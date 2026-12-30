import {ActivityStatus, Role} from './models';

const AVATAR_COLORS = [
    'bg-blue-600',
    'bg-purple-600',
    'bg-emerald-600',
    'bg-amber-500',
    'bg-rose-500',
    'bg-sky-600',
    'bg-teal-600',
    'bg-orange-500',
];

export function initials(name: string | null | undefined): string {
    if (!name) return '?';
    const parts = name.trim().split(/\s+/).filter(Boolean);
    if (parts.length === 0) return '?';
    if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
    return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase();
}

export function avatarColor(name: string | null | undefined): string {
    if (!name) return AVATAR_COLORS[0];
    let hash = 0;
    for (let i = 0; i < name.length; i++) {
        hash = (hash * 31 + name.charCodeAt(i)) >>> 0;
    }
    return AVATAR_COLORS[hash % AVATAR_COLORS.length];
}

export const STATUS_META: Record<ActivityStatus, { label: string; badge: string; dot: string }> = {
    DRAFT: {label: 'Draft', badge: 'bg-slate-100/80 text-slate-600 border border-slate-200/60', dot: 'bg-slate-400'},
    PENDING_REVIEW: {
        label: 'Pending Review',
        badge: 'bg-amber-50/80 text-amber-700 border border-amber-200/60',
        dot: 'bg-amber-500'
    },
    APPROVED: {
        label: 'Approved',
        badge: 'bg-emerald-50/80 text-emerald-700 border border-emerald-200/60',
        dot: 'bg-emerald-500'
    },
    REJECTED: {label: 'Rejected', badge: 'bg-rose-50/80 text-rose-700 border border-rose-200/60', dot: 'bg-rose-500'},
    MODIFIED_APPROVED: {
        label: 'Modified & Approved',
        badge: 'bg-indigo-50/80 text-indigo-700 border border-indigo-200/60',
        dot: 'bg-indigo-500'
    },
};

export const ROLE_META: Record<Role, { label: string; badge: string; icon: string }> = {
    DEVELOPER: {label: 'Developer', badge: 'bg-blue-50 text-blue-700 border border-blue-200', icon: ''},
    CHAPTER_LEADER: {label: 'Chapter Lead', badge: 'bg-purple-50 text-purple-700 border border-purple-200', icon: ''},
    TEAM_LEADER: {label: 'Team Lead', badge: 'bg-amber-50 text-amber-700 border border-amber-200', icon: ''},
    SUPER_ADMIN: {label: 'Super Admin', badge: 'bg-red-50 text-red-700 border border-red-200', icon: ''},
};

export const CATEGORY_META: Record<string, { badge: string }> = {
    ENGINEERING: {badge: 'bg-blue-50 text-blue-700 border-blue-200'},
    QUALITY: {badge: 'bg-emerald-50 text-emerald-700 border-emerald-200'},
    ARCHITECTURE: {badge: 'bg-purple-50 text-purple-700 border-purple-200'},
    DEVOPS: {badge: 'bg-amber-50 text-amber-700 border-amber-200'},
    LEADERSHIP: {badge: 'bg-rose-50 text-rose-700 border-rose-200'},
};

export const CATEGORY_LABELS: Record<string, string> = {
    ENGINEERING: 'Engineering',
    QUALITY: 'Quality',
    ARCHITECTURE: 'Architecture',
    DEVOPS: 'DevOps',
    LEADERSHIP: 'Leadership',
};

const MONTHS = [
    'January', 'February', 'March', 'April', 'May', 'June',
    'July', 'August', 'September', 'October', 'November', 'December',
];

export function formatDate(value: string | null | undefined): string {
    if (!value) return '—';
    const d = new Date(value);
    if (isNaN(d.getTime())) return value;
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return `${y}-${m}-${day}`;
}

export function formatDateTime(value: string | null | undefined): string {
    if (!value) return '—';
    const d = new Date(value);
    if (isNaN(d.getTime())) return value;
    const hh = String(d.getHours()).padStart(2, '0');
    const mm = String(d.getMinutes()).padStart(2, '0');
    return `${formatDate(value)} ${hh}:${mm}`;
}

export function monthLabel(year: number, month: number): string {
    return `${MONTHS[month - 1]} ${year}`;
}

export function recentMonths(count = 12): { year: number; month: number; label: string }[] {
    const now = new Date();
    const out: { year: number; month: number; label: string }[] = [];
    for (let i = 0; i < count; i++) {
        const d = new Date(now.getFullYear(), now.getMonth() - i, 1);
        out.push({
            year: d.getFullYear(),
            month: d.getMonth() + 1,
            label: monthLabel(d.getFullYear(), d.getMonth() + 1)
        });
    }
    return out;
}

export function weekLabel(date: Date): string {
    const startOfWeek = new Date(date);
    const day = (date.getDay() + 6) % 7;
    startOfWeek.setDate(date.getDate() - day);
    const weekNum = Math.ceil(((startOfWeek.getDate() + 1) / 7));
    const monthAbbr = startOfWeek.toLocaleString('en-US', {month: 'short'});
    return `${monthAbbr} W${weekNum}`;
}

export function weekKeysOfMonth(year: number, month: number): string[] {
    const first = new Date(year, month - 1, 1);
    const last = new Date(year, month, 0);
    const keys: string[] = [];
    const seen = new Set<string>();
    for (const d = new Date(first); d <= last; d.setDate(d.getDate() + 1)) {
        const k = weekLabel(new Date(d));
        if (!seen.has(k)) {
            seen.add(k);
            keys.push(k);
        }
    }
    return keys;
}

export function formatNumber(value: number | null | undefined): string {
    if (value === null || value === undefined) return '0';
    const rounded = Math.round(value * 10) / 10;
    return rounded % 1 === 0 ? String(Math.round(rounded)) : rounded.toFixed(1);
}

export function formatHours(value: number | null | undefined): string {
    return `${formatNumber(value)}h`;
}

export interface ChartPoint {
    label: string;
    value: number;
    color?: string;
}

export const CHART_COLORS = [
    '#2563eb', '#10b981', '#f59e0b', '#8b5cf6', '#ef4444',
    '#0ea5e9', '#14b8a6', '#f97316', '#ec4899', '#84cc16',
];

export function downloadCsv(filename: string, rows: (string | number | null)[][]): void {
    const escape = (v: string | number | null) => {
        const s = v === null || v === undefined ? '' : String(v);
        return /[",\n]/.test(s) ? `"${s.replace(/"/g, '""')}"` : s;
    };
    const csv = rows.map((r) => r.map(escape).join(',')).join('\n');
    const blob = new Blob(['\uFEFF' + csv], {type: 'text/csv;charset=utf-8;'});
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = filename;
    a.click();
    URL.revokeObjectURL(url);
}
