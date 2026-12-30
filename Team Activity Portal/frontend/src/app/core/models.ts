export type Role = 'DEVELOPER' | 'CHAPTER_LEADER' | 'TEAM_LEADER' | 'SUPER_ADMIN';

export type ActivityStatus =
    | 'DRAFT'
    | 'PENDING_REVIEW'
    | 'APPROVED'
    | 'REJECTED'
    | 'MODIFIED_APPROVED';

export type ReviewAction = 'APPROVED' | 'REJECTED' | 'MODIFIED' | 'MODIFIED_APPROVED';

export type Category = 'ENGINEERING' | 'QUALITY' | 'ARCHITECTURE' | 'DEVOPS' | 'LEADERSHIP';

export interface UserListEntry {
    email: string;
    name: string;
    role: Role;
    state: boolean;
}

export interface LoginRequest {
    email: string;
    password: string;
}

export interface LoginResponse {
    token: string;
    email: string;
    role: string;
    userId: number;
    name: string;
    state?: boolean;
    joinedDate?: string;
    squads?: MySquad[];
}

export interface SquadMember {
    id: number;
    name: string;
    email: string;
    role: Role;
}

export interface MySquad {
    id: number;
    name: string;
    chapterLeadId?: number;
    chapterLeadName?: string;
    chapterLead?: { id: number; name?: string };
    members?: SquadMember[];
}

export interface CurrentUser {
    id: number;
    name: string;
    email: string;
    role: Role;
    state: boolean;
    joinedDate: string | null;
    squads: MySquad[];
}

export interface User {
    id: number;
    name: string;
    email: string;
    joinedDate: string;
    role: Role;
    state: boolean;
    squadIds: number[] | null;
}

export interface ChangePasswordRequest {
    oldPassword: string;
    newPassword: string;
}

export interface RegisterRequest {
    name: string;
    email: string;
    role: Role;
    squadIds?: number[];
}

export interface ActivityType {
    id: number;
    name: string;
    weight: number;
    category: Category;
    usageCount?: number;
}

export interface Squad {
    id: number;
    name: string;
    chapterLeadId: number;
    chapterLeadName: string;
    chapterLead?: { id: number; name?: string };
    developerCount?: number;
    totalActivities?: number;
}

export interface Activity {
    id: number;
    developerId: number;
    squadId: number | null;
    squadDeleted?: boolean;
    activityTypeId: number;
    status: ActivityStatus;
    developerName: string;
    squadName: string;
    activityTypeName: string;
    date: string;
    scope: string;
    userStoryUrl: string | null;
    description: string | null;
    duration: number;
    weight: number;
    points: number;
    createdDate: string;
    submittedDate: string | null;
    reviews?: Review[];
    originalDuration?: number;
}

export interface ActivityPayload {
    developerId: number;
    squadId: number;
    activityTypeId: number;
    date: string;
    scope: string;
    userStoryUrl?: string;
    description?: string;
    duration: number;
    idempotencyKey?: string;
    submitForReview?: boolean;
}

export interface Review {
    id: number;
    action: ReviewAction;
    comment: string | null;
    activityId: number;
    reviewerId: number;
    reviewerName: string;
    reviewedAt: string;
    modifiedDuration?: number | null;
}

export interface ReviewPayload {
    action: ReviewAction;
    comment?: string;
    activityId: number;
    reviewerId: number;
    modifiedDuration?: number;
    activityTypeId?: number;
    scope?: string;
    description?: string;
    userStoryUrl?: string;
    date?: string;
}

export interface DashboardData {
    thisWeekHours?: number;
    monthlyApprovedPoints?: number;
    pendingReviewCount?: number;
    rejectedThisMonthCount?: number;
    teamPointsThisMonth?: number;
    activeDevelopersCount?: number;
    activitiesLoggedThisMonthCount?: number;
    reviewedThisMonthCount?: number;
    weeklyPointsTrend?: Record<string, number>;
    pointsBySquad?: Record<string, number>;
    statusSummary?: Record<string, number>;
    recentActivities?: Activity[];
    pendingReviewActivities?: Activity[];
}

export interface IndividualReport {
    developerId: number;
    developerName: string;
    approvedPoints: number;
    approvedHours: number;
    pendingCount: number;
    rejectedCount: number;
    draftsCount: number;
}

export type IndividualReportDto = IndividualReport;

export interface TeamReport {
    squadId: number;
    squadName: string;
    approvedPoints: number;
    approvedHours: number;
    pendingCount: number;
    rejectedCount: number;
    draftsCount: number;
}

export interface ApiError {
    timestamp?: string;
    status?: number;
    error?: string;
    message?: string;
    fieldErrors?: Record<string, string>;
}

export interface ActivityLog {
    id: number;
    activityId: number;
    actionType: string;
    performedBy: string;
    description: string;
    timestamp: string;
}
export interface Notification {
    id?: number;
    message: string;
    createdAt: string;
    isRead: boolean;
}