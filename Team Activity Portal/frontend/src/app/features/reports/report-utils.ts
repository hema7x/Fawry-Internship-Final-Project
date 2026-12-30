import {Activity} from '../../core/models';
import {ChartPoint, weekKeysOfMonth, weekLabel} from '../../core/utils';

export function inMonth(activity: Activity, year: number, month: number): boolean {
    const d = new Date(activity.date);
    return d.getFullYear() === year && d.getMonth() + 1 === month;
}

export function filterMonth(activities: Activity[], year: number, month: number): Activity[] {
    return activities.filter((a) => inMonth(a, year, month));
}

const APPROVED_STATUSES = new Set(['APPROVED', 'MODIFIED_APPROVED']);

export function isApproved(activity: Activity): boolean {
    return APPROVED_STATUSES.has(activity.status);
}

export function weeklySeries(activities: Activity[]): {
    name: string;
    color: string;
    points: ChartPoint[];
}[] {
    const keys = weekKeysOfMonth(
        new Date().getFullYear(),
        new Date().getMonth() + 1
    );

    const base = activities.length > 0 ? new Date(activities[0].date) : new Date();
    const monthKeys = weekKeysOfMonth(base.getFullYear(), base.getMonth() + 1);
    const order = monthKeys.length > 0 ? monthKeys : keys;

    const hoursMap = new Map<string, number>(order.map((k) => [k, 0]));
    const pointsMap = new Map<string, number>(order.map((k) => [k, 0]));

    for (const a of activities) {
        if (!isApproved(a)) continue;
        const key = weekLabel(new Date(a.date));
        if (hoursMap.has(key)) {
            hoursMap.set(key, (hoursMap.get(key) ?? 0) + Number(a.duration ?? 0));
            pointsMap.set(key, (pointsMap.get(key) ?? 0) + Number(a.points ?? 0));
        }
    }

    const round = (v: number) => Math.round(v * 10) / 10;
    return [
        {
            name: 'Points',
            color: '#2563eb',
            points: order.map((k) => ({label: k, value: round(pointsMap.get(k) ?? 0)})),
        },
        {
            name: 'Hours',
            color: '#10b981',
            points: order.map((k) => ({label: k, value: round(hoursMap.get(k) ?? 0)})),
        },
    ];
}

export function pointsByType(activities: Activity[]): ChartPoint[] {
    const map = new Map<string, number>();
    for (const a of activities) {
        if (!isApproved(a)) continue;
        map.set(a.activityTypeName, (map.get(a.activityTypeName) ?? 0) + Number(a.points ?? 0));
    }
    return [...map.entries()]
        .map(([label, value]) => ({label, value: Math.round(value * 10) / 10}))
        .sort((x, y) => y.value - x.value);
}

export function pointsByScope(activities: Activity[]): ChartPoint[] {
    const map = new Map<string, number>();
    for (const a of activities) {
        if (!isApproved(a)) continue;
        map.set(a.scope, (map.get(a.scope) ?? 0) + Number(a.points ?? 0));
    }
    return [...map.entries()]
        .map(([label, value]) => ({label, value: Math.round(value * 10) / 10}))
        .sort((x, y) => y.value - x.value);
}

export function pointsByDeveloper(activities: Activity[]): ChartPoint[] {
    const map = new Map<string, number>();
    for (const a of activities) {
        if (!isApproved(a)) continue;
        map.set(a.developerName, (map.get(a.developerName) ?? 0) + Number(a.points ?? 0));
    }
    return [...map.entries()]
        .map(([label, value]) => ({label, value: Math.round(value * 10) / 10}))
        .sort((x, y) => y.value - x.value);
}

export function pointsBySquad(activities: Activity[]): ChartPoint[] {
    const map = new Map<string, number>();
    for (const a of activities) {
        if (!isApproved(a)) continue;
        map.set(a.squadName, (map.get(a.squadName) ?? 0) + Number(a.points ?? 0));
    }
    return [...map.entries()]
        .map(([label, value]) => ({label, value: Math.round(value * 10) / 10}))
        .sort((x, y) => y.value - x.value);
}

export function statusBreakdown(activities: Activity[]): Record<string, number> {
    const out: Record<string, number> = {
        DRAFT: 0,
        PENDING_REVIEW: 0,
        APPROVED: 0,
        REJECTED: 0,
        MODIFIED_APPROVED: 0,
    };
    for (const a of activities) {
        out[a.status] = (out[a.status] ?? 0) + 1;
    }
    return out;
}

export function summaryMetrics(activities: Activity[]): {
    total: number;
    approvalRate: number | null;
    avgPoints: number | null;
    avgHours: number | null;
} {
    const total = activities.length;
    const approved = activities.filter(isApproved).length;
    const approvedList = activities.filter(isApproved);
    const sumPoints = approvedList.reduce((s, a) => s + Number(a.points ?? 0), 0);
    const sumHours = approvedList.reduce((s, a) => s + Number(a.duration ?? 0), 0);

    return {
        total,
        approvalRate: total > 0 ? Math.round((approved / total) * 100) : null,
        avgPoints: approvedList.length > 0 ? Math.round((sumPoints / approvedList.length) * 10) / 10 : null,
        avgHours: approvedList.length > 0 ? Math.round((sumHours / approvedList.length) * 10) / 10 : null,
    };
}
