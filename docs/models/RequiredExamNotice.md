# RequiredExamNotice (proposed)

**Status:** Spec only — not yet a Java class.  
**Purpose:** View/DTO for one outstanding **required** exam the student must still answer. Used by dashboard (and optionally diagnostic landing) attributes; not a persisted entity by itself.

## Fields

| Field | Type | Notes |
|-------|------|-------|
| kind | RequiredExamKind | `DIAGNOSTIC`, `WEEKLY_EXAM`, `CHECKPOINT` |
| severity | RequiredExamSeverity | `DUE` (still open) or `MISSED` / `INCOMPLETE` (gate or week ended unfinished) |
| ctaPath | String | App-relative path, e.g. `/user/weekly` |
| regimenId | Long? | Set for weekly / checkpoint notices |
| attemptId | Long? | Optional resume target for in-progress diagnostic / weekly |
| followUpSent | boolean | True when the matching email dedupe row exists |
| followUpEmail | String? | Address shown in dashboard hint when mail was sent |

## Related enums (proposed)

### RequiredExamKind

| Value | Meaning |
|-------|---------|
| DIAGNOSTIC | Placement exam incomplete |
| WEEKLY_EXAM | Official weekly form without `official_attempt_id` |
| CHECKPOINT | Required mid-week checkpoint unfinished |

### RequiredExamSeverity

| Value | Meaning |
|-------|---------|
| DUE | Still within the window; nudge |
| MISSED | Week ended without completion (weekly / checkpoint) |
| INCOMPLETE | Diagnostic gate still open (includes expired attempts that require retake) |

## Persistence note

Email dedupe today lives in `regimen_follow_ups` + `FollowUpKind` (week-scoped only). For diagnostic (user-scoped), either:

1. Add `DIAGNOSTIC_DUE` / `DIAGNOSTIC_ABANDONED` to a new `user_follow_ups (user_id, kind, sent_at)` table with unique `(user_id, kind)`, **or**
2. Generalize follow-ups into one table with nullable `user_id` / `regimen_id` and a check that exactly one scope is set.

Prefer (1) for a smaller first change. Keep writing bodies through `email_outbox` via `MailService`.

See [feature overview](../features/required-exam-notifications/overview.md).
