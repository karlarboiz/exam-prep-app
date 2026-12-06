# User follow-up

**Source:** `com.examprep.model.UserFollowUpKind`  
**Table:** `user_follow_ups`

One row per user and diagnostic follow-up kind. The required-exam notice sweep inserts the row only after `MailService` writes the email, so the same follow-up is not sent twice.

| Field | Type | Notes |
|-------|------|-------|
| id | Long | Primary key |
| userId | Long | Student who received the follow-up |
| kind | UserFollowUpKind | `DIAGNOSTIC_DUE`, `DIAGNOSTIC_ABANDONED` |
| sentAt | LocalDateTime | When the outbox row was written |

Unique `(user_id, kind)`.
