# API Contract

- Base URL: `http://localhost:8080`
- Format: JSON, except where a response is marked as plain text
- Interactive docs: `http://localhost:8080/swagger-ui.html` while the backend is running
- OpenAPI document: `http://localhost:8080/v3/api-docs`

**Contents:** [Authentication](#authentication) · [Errors](#errors) · [Auth](#auth) · [Users](#users) · [Squads](#squads) · [Activity types](#activity-types) · [Activities](#activities) · [Reviews](#reviews) · [Dashboards](#dashboards) · [Reports](#reports) · [Notifications](#notifications) · [WebSocket](#websocket)

## Authentication

Get a token from `POST /auth/login` and send it with every other request:

```
Authorization: Bearer <token>
```

Tokens last 10 hours. Only `POST /auth/login`, `GET /auth/users/list` and the Swagger pages work without one. The WebSocket takes the token when it [connects](#websocket).

The tables below shorten the roles to **DEV** (`DEVELOPER`), **CL** (`CHAPTER_LEADER`), **TL** (`TEAM_LEADER`) and **SA** (`SUPER_ADMIN`). "Any" means any signed-in user.

## Errors

```json
{
  "timestamp": "2026-01-05T10:15:30.123",
  "status": 404,
  "error": "Not Found",
  "message": "Activity not found with id: 99"
}
```

Validation errors replace `message` with `fieldErrors`:

```json
{
  "timestamp": "2026-01-05T10:15:30.123",
  "status": 400,
  "error": "Validation Failed",
  "fieldErrors": { "duration": "Duration must be at least 0.5 hours" }
}
```

| Status | When |
|---|---|
| 400 | Validation failed, malformed JSON, or a value is not allowed (such as a non-numeric ID or month 13) |
| 401 | Wrong old password when changing a password |
| 403 | Missing or invalid token, or role not allowed by the URL rules: **empty body**. Refused by a business rule: JSON body with `Access denied`. |
| 404 | Record or URL not found |
| 405, 415 | Wrong HTTP method, or a body that is not JSON |
| 409 | The action does not fit the record's current status, or a database constraint failed |
| 500 | Unexpected server error |

`/auth/login` and `/auth/register` return their errors as plain text.

## Auth

| Method | Path | Roles | Success |
|---|---|---|---|
| POST | `/auth/login` | Public | 200 profile + token |
| GET | `/auth/users/list` | Public | 200 list of `{ email, name, role, state }`, used by the account list on the sign-in page |
| GET | `/auth/me` | Any | 200 profile |
| POST | `/auth/register` | TL, SA | 200 plain text |

### `POST /auth/login`

```json
{ "email": "dev1@portal.com", "password": "..." }
```

```json
{
  "id": 8,
  "name": "Ahmed Ali",
  "email": "dev1@portal.com",
  "role": "ROLE_DEVELOPER",
  "state": true,
  "joinedDate": "2025-01-15",
  "squads": [
    { "id": 1, "name": "Growth", "chapterLeadId": 4, "chapterLeadName": "Karim Growth" }
  ],
  "token": "<jwt>"
}
```

- `role` has the `ROLE_` prefix here, but not in `/auth/me`.
- TL and SA receive every active squad. A squad's `members` (`id`, `name`, `email`, `role`) are included only for TL, SA and that squad's chapter lead.
- Wrong credentials and deactivated accounts both return 403.

### `POST /auth/register`

```json
{ "name": "Sara", "email": "sara@example.com", "role": "DEVELOPER", "squadIds": [1, 2] }
```

- The new account gets the system's default password, which the response text contains. A `password` in the request is ignored.
- Only SA can create a `TEAM_LEADER`. Nobody can create a `SUPER_ADMIN`.
- `squadIds` is optional and ignored for `TEAM_LEADER`.
- Errors return 400.

## Users

| Method | Path | Roles | Body | Success |
|---|---|---|---|---|
| GET | `/user/viewall` | CL, TL, SA | | 200 `User[]` |
| PATCH | `/user/update/{id}` | TL, SA | `User` fields to change | 200 `User` |
| PATCH | `/user/changepassword/{id}` | Any | `{ "oldPassword", "newPassword" }` | 204 |
| PATCH | `/user/deactivate/{id}` | TL, SA | | 204 |
| PATCH | `/user/reactivate/{id}` | TL, SA | | 204 |

**User**

| Field | Type | Notes |
|---|---|---|
| `id` | number | Read-only |
| `name` | string | |
| `email` | string | Unique |
| `role` | enum | |
| `state` | boolean | Read-only; `false` means deactivated |
| `joinedDate` | date | Read-only |
| `squadIds` | number[] | Replaces the full list when sent; ignored for TL |

- A `SUPER_ADMIN` cannot be modified or deactivated. Only SA can modify a `TEAM_LEADER` or assign that role.
- `password` is ignored by the update endpoint.

## Squads

| Method | Path | Roles | Body | Success |
|---|---|---|---|---|
| GET | `/squad/viewAll` | CL, TL, SA | | 200 `Squad[]`, active squads only |
| POST | `/squad/add` | TL, SA | `{ "name", "chapterLeadId" }` | 201 `Squad` |
| PATCH | `/squad/update/{id}` | TL, SA | `name` and/or `chapterLeadId` | 200 `Squad` |
| DELETE | `/squad/delete/{squadid}` | TL, SA | | 204 |
| DELETE | `/squad/{squadid}/deleteUser/{userid}` | TL, SA | | 200 `Squad` |

**Squad:** `id`, `name`, `chapterLeadId`, `chapterLeadName`, `developerCount` (members other than the chapter lead), `totalActivities`.

Deleting a squad is a soft delete: members are unlinked, activities are kept. The capital A in `/squad/viewAll` matters.

## Activity types

| Method | Path | Roles | Body | Success |
|---|---|---|---|---|
| GET | `/activitytype/viewall` | Any | | 200 `ActivityType[]`, including deleted ones |
| GET | `/activitytype/active` | TL, SA | | 200 `ActivityType[]` |
| POST | `/activitytype/add` | TL, SA | `{ "name", "weight", "category" }` | 201 `ActivityType` |
| PATCH | `/activitytype/update/{id}` | TL, SA | Fields to change | 200 `ActivityType` |
| DELETE | `/activitytype/delete/{id}` | TL, SA | | 204 (soft delete) |

**ActivityType:** `id`, `name`, `weight` (positive), `category`, `usageCount` (read-only).

## Activities

| Method | Path | Roles | Success |
|---|---|---|---|
| POST | `/activity/add` | Any | 201 `Activity` |
| GET | `/activity/viewall` | Any | 200 page of `Activity` |
| GET | `/activity/{id}` | Any | 200 `Activity` with `reviews` |
| GET | `/activity/{id}/logs` | Any | 200 `ActivityLog[]`, newest first |
| GET | `/activity/developer/{developerId}` | Self, CL of that developer's squad, TL, SA | 200 `Activity[]` |
| GET | `/activity/squad/{squadId}` | CL of that squad, TL, SA | 200 `Activity[]` |
| GET | `/activity/pendingreviews` | CL (squads they lead), TL, SA (all) | 200 `Activity[]` |
| PATCH | `/activity/update/{id}` | Owner, CL of the squad, TL, SA | 200 `Activity` |
| PATCH | `/activity/{id}/submit` | Owner, CL of the squad, TL, SA | 200 `Activity` |
| DELETE | `/activity/delete/{id}` | Owner | 200 plain text |

### Request body for add and update

```json
{
  "developerId": 8,
  "squadId": 1,
  "activityTypeId": 2,
  "date": "2026-01-05",
  "scope": "Payment gateway",
  "description": "Webhook handler",
  "duration": 4.5,
  "userStoryUrl": "https://example.com/story/1",
  "idempotencyKey": "3f0c2a52-6a53-4d0e-9b8e-0a4f5f0f7f11",
  "submitForReview": true
}
```

| Field | Required | Rules |
|---|---|---|
| `developerId`, `squadId`, `activityTypeId` | Yes | Must exist. `developerId` is not changed by an update. |
| `date` | Yes | Not in the future |
| `scope`, `description` | Yes | Not blank |
| `duration` | Yes | Hours, at least 0.5 |
| `userStoryUrl` | No | |
| `idempotencyKey` | No | Max 36 characters. Repeating a key on add returns the original activity instead of creating another. |
| `submitForReview` | No | Add only. `true` submits immediately; otherwise the activity is saved as `DRAFT`. |

Although update is a `PATCH`, it validates the body the same way as add, so send all the required fields.

### Response

The request fields (except `submitForReview`, which is only an instruction) plus the read-only `id`, `status`, `developerName`, `squadName`, `squadDeleted`, `activityTypeName`, `weight`, `points`, `createdDate`, `submittedDate` and `reviews`. Fields with no value are omitted.

### Rules

- `points = duration × weight`, where `weight` is copied from the activity type.
- Logging for someone else: DEV cannot. CL can for developers in squads they lead. TL can for DEV and CL. The person must be an active member of the squad.
- Submitting moves `DRAFT` or `REJECTED` to `PENDING_REVIEW`. When TL or SA submits, the activity is approved immediately.
- `APPROVED` and `MODIFIED_APPROVED` activities cannot be updated (409).
- Only `DRAFT` activities can be deleted (409 otherwise). Their logs and reviews are deleted too.

### Paging

`GET /activity/viewall?page=0&size=10&sortDir=desc`

| Parameter | Default | Notes |
|---|---|---|
| `page` | `0` | Zero-based |
| `size` | `10` | Default comes from `app.pagination.default-size` |
| `sortDir` | `desc` | `asc` or `desc`, by activity date |

The response is a Spring `Page`: the items are in `content`, next to `totalElements`, `totalPages`, `number` and `size`.

**ActivityLog:** `id`, `activityId`, `actionType` (`CREATED`, `SUBMITTED`, `APPROVED`, `UPDATED`, `REVIEWED`), `performedBy`, `description`, `timestamp`.

## Reviews

| Method | Path | Roles | Success |
|---|---|---|---|
| POST | `/review/add` | CL of the squad, TL, SA | 201 `Review` |
| GET | `/review/viewReviewByActivity/{id}` | Owner, members of the squad, TL, SA | 200 `Review[]` |

```json
{
  "activityId": 79,
  "reviewerId": 2,
  "action": "MODIFIED_APPROVED",
  "comment": "Adjusted the hours",
  "modifiedDuration": 3
}
```

| `action` | New status | Comment |
|---|---|---|
| `APPROVED` | `APPROVED` | Optional |
| `REJECTED` | `REJECTED` | Required |
| `MODIFIED` | `DRAFT`, back to the owner | Required |
| `MODIFIED_APPROVED` | `MODIFIED_APPROVED` | Optional |

- The activity must be `PENDING_REVIEW`, otherwise 409.
- `reviewerId` must be present, but the server ignores its value and records the signed-in user.
- With `MODIFIED` and `MODIFIED_APPROVED` the reviewer can also change `modifiedDuration`, `activityTypeId`, `scope`, `description`, `userStoryUrl` and `date`. Points are recalculated.

**Review:** `id`, `activityId`, `action`, `comment`, `reviewerId`, `reviewerName`, `reviewedAt`.

## Dashboards

| Method | Path | Roles | Fields |
|---|---|---|---|
| GET | `/dashboard/developer/{developerId}` | DEV, own ID only | `thisWeekHours`, `monthlyApprovedPoints`, `pendingReviewCount`, `rejectedThisMonthCount`, `recentActivities` (last 5), `statusSummary` |
| GET | `/dashboard/chapter-leader` | CL | `pendingReviewCount`, `teamPointsThisMonth`, `activeDevelopersCount`, `reviewedThisMonthCount`, `pendingReviewActivities`, `pointsBySquad` |
| GET | `/dashboard/team-leader` | TL, SA | `pendingReviewCount`, `teamPointsThisMonth`, `activeDevelopersCount`, `activitiesLoggedThisMonthCount`, `pendingReviewActivities`, `pointsBySquad`, `weeklyPointsTrend` (5 weeks) |

`pointsBySquad`, `weeklyPointsTrend` and `statusSummary` are objects that map a name to a number. A chapter leader with no squads receives only the four counters, all zero.

## Reports

| Method | Path | Roles |
|---|---|---|
| GET | `/report/viewUserReport/{userId}/{year}/{month}` | Self, CL of that user's squad, TL, SA |
| GET | `/report/viewTeamReport/{squadId}/{year}/{month}` | CL of that squad, TL, SA |
| GET | `/report/viewAllTeamsReport/{year}/{month}` | TL, SA |
| GET | `/report/viewChapterLeadReport/{year}/{month}` | CL, across the squads they lead |

`month` is 1 to 12. All four return the same totals:

```json
{
  "squadId": 1,
  "squadName": "Growth",
  "approvedPoints": 64.25,
  "approvedHours": 30.5,
  "pendingCount": 0,
  "rejectedCount": 1,
  "draftsCount": 0
}
```

The user report has `developerId` and `developerName` instead of `squadId` and `squadName`. The reports that cover several squads return `squadId: 0`.

## Notifications

All of these act on the signed-in user's own notifications.

| Method | Path | Success |
|---|---|---|
| GET | `/notifications` | 200 `Notification[]`, newest first |
| GET | `/notifications/unread-count` | 200 `{ "count": 1 }` |
| PATCH | `/notifications/{id}/read` | 204 |
| PATCH | `/notifications/read-all` | 204 |

```json
{
  "id": 5,
  "recipientId": 8,
  "recipientName": "Ahmed Ali",
  "type": "ACTIVITY_REVIEWED",
  "message": "Your activity 'Payment gateway' was approved by Tarek TeamLead",
  "referenceId": 79,
  "createdAt": "2026-01-05T10:15:30.123",
  "isRead": false
}
```

## WebSocket

STOMP at `/ws`, with or without SockJS. New notifications are pushed as the same `Notification` JSON to:

- `/topic/notifications-{userId}` (used by the frontend)
- `/queue/notifications-{userId}`

Send the token in the STOMP `CONNECT` frame as `Authorization: Bearer <token>`. Users can subscribe only to their own two destinations, and clients cannot send messages. Anything else is refused and the connection is closed.
