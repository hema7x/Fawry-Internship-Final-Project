# Entity Relationship Diagram

Database: MySQL 8, schema `team_activity_portal_db`. Hibernate creates and updates the tables from the entity classes in [`Entity/`](../backend/src/main/java/com/intern/team_activity_portal/Entity) (`spring.jpa.hibernate.ddl-auto=update`).

![ERD of the Team Activity Portal database](images/erd.png)

<details>
<summary>Editable Mermaid version</summary>

```mermaid
erDiagram
    USERS ||--o{ USER_SQUAD : "belongs to"
    SQUADS ||--o{ USER_SQUAD : "has members"
    USERS ||--o{ SQUADS : "leads (chapter_lead_id)"
    USERS ||--o{ ACTIVITIES : "logs (developer_id)"
    SQUADS |o--o{ ACTIVITIES : "groups"
    ACTIVITY_TYPES ||--o{ ACTIVITIES : "classifies"
    ACTIVITIES ||--o{ ACTIVITY_REVIEWS : "receives"
    USERS ||--o{ ACTIVITY_REVIEWS : "writes (reviewer_id)"
    ACTIVITIES ||--o{ ACTIVITY_LOGS : "is audited by"
    USERS ||--o{ NOTIFICATIONS : "receives (recipient_id)"

    USERS {
        bigint id PK
        varchar name
        varchar email UK
        varchar password "BCrypt hash"
        date joined_date
        bit state "true = active"
        enum role
    }
    SQUADS {
        bigint id PK
        varchar name
        bit deleted "soft delete"
        bigint chapter_lead_id FK
    }
    USER_SQUAD {
        bigint user_id FK
        bigint squad_id FK
    }
    ACTIVITY_TYPES {
        bigint id PK
        varchar name
        decimal weight
        enum category
        bit deleted "soft delete"
    }
    ACTIVITIES {
        bigint id PK
        bigint developer_id FK
        bigint squad_id FK "nullable"
        bigint activity_type_id FK
        varchar squad_name "copied at creation"
        date activity_date
        varchar scope
        varchar user_story_url "nullable, max 2048"
        text description "nullable"
        decimal duration "hours"
        decimal weight "copied from type"
        decimal points "duration x weight"
        enum status
        datetime created_date
        datetime submitted_date "nullable"
        varchar idempotency_key UK "nullable, max 36"
    }
    ACTIVITY_REVIEWS {
        bigint id PK
        bigint activity_id FK
        bigint reviewer_id FK
        enum action
        text comment "nullable"
        datetime reviewed_at "nullable"
    }
    ACTIVITY_LOGS {
        bigint id PK
        bigint activity_id FK
        varchar action_type
        varchar performed_by "name, not an FK"
        varchar description "max 500"
        datetime timestamp
    }
    NOTIFICATIONS {
        bigint id PK
        bigint recipient_id FK
        enum type
        varchar message "max 500"
        bigint reference_id "nullable, not an FK"
        bit is_read
        datetime created_at
    }
```

</details>

When the entities change, update both the image and the Mermaid version.

Columns are `NOT NULL` unless marked nullable. Every `id` is auto-increment.

## Relationships

| From | To | Type | Notes |
|---|---|---|---|
| `users` | `squads` | many-to-many | Through `user_squad`, which has no primary key or unique constraint. |
| `squads` | `users` | many-to-one | Each squad has exactly one chapter lead; a user can lead several squads. |
| `activities` | `users` | many-to-one | The person the work belongs to, not necessarily the person who logged it. |
| `activities` | `squads` | many-to-one | Optional in the database, required by the API. |
| `activities` | `activity_types` | many-to-one | |
| `activity_reviews` | `activities`, `users` | many-to-one | Deleting an activity cascades to its reviews through JPA. |
| `activity_logs` | `activities` | many-to-one | No cascade: the service deletes the logs before it deletes a draft. |
| `notifications` | `users` | many-to-one | `reference_id` holds the ID of an activity, squad or user, depending on `type`. |

## Enums

| Column | Values |
|---|---|
| `users.role` | `DEVELOPER`, `CHAPTER_LEADER`, `TEAM_LEADER`, `SUPER_ADMIN` |
| `activities.status` | `DRAFT`, `PENDING_REVIEW`, `APPROVED`, `REJECTED`, `MODIFIED_APPROVED`, `DELETED` (never set by the current code) |
| `activity_reviews.action` | `APPROVED`, `REJECTED`, `MODIFIED`, `MODIFIED_APPROVED` |
| `activity_types.category` | `ENGINEERING`, `QUALITY`, `ARCHITECTURE`, `DEVOPS`, `LEADERSHIP` |
| `notifications.type` | `ACTIVITY_SUBMITTED`, `ACTIVITY_REVIEWED`, `ACTIVITY_LOGGED_FOR_YOU`, `MEMBER_ADDED_TO_SQUAD`, `MEMBER_REMOVED_FROM_SQUAD`, `SQUAD_CREATED`, `NEW_USER_REGISTERED` |

## Indexes

Besides primary, unique and foreign keys:

| Table | Index | Columns |
|---|---|---|
| `activities` | `idx_activity_status` | `status` |
| `activities` | `idx_activity_developer_date` | `developer_id`, `activity_date` |
| `activities` | `idx_activity_squad_status` | `squad_id`, `status` |
| `activities` | `idx_activity_date` | `activity_date` |
| `notifications` | `idx_notification_recipient_read` | `recipient_id`, `is_read` |
| `notifications` | `idx_notification_created_at` | `created_at` |
