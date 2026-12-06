# RequiredExamNotice

**Source:** `com.examprep.model.RequiredExamNotice`  
**Status:** Shipped (DTO).  
**Purpose:** View/DTO for one outstanding **required** exam the student must still answer. Used by dashboard (and optionally diagnostic landing) attributes; not a persisted entity by itself.

Built by `RequiredExamNoticeService.listOutstanding(userId)` in priority order: diagnostic → weekly exam → checkpoint. Optional practice is never included.

## Fields

| Field | Type | Notes |
|-------|------|-------|
| kind | RequiredExamKind | `DIAGNOSTIC`, `WEEKLY_EXAM`, `CHECKPOINT` |
| severity | RequiredExamSeverity | `DUE` (still open), `MISSED` (week ended unfinished), or `INCOMPLETE` (diagnostic gate open) |
| ctaPath | String | App-relative path: `/user/diagnostic`, `/user/weekly`, or `/user/checkpoint` |
| regimenId | Long? | Set for weekly / checkpoint notices |
| attemptId | Long? | Resume target for in-progress diagnostic / weekly / checkpoint when available |
| followUpSent | boolean | True when the matching email dedupe row exists |
| followUpEmail | String? | Address shown in dashboard hint when mail was sent |

## Related enums

### RequiredExamKind

| Value | Meaning |
|-------|---------|
| DIAGNOSTIC | Placement exam incomplete |
| WEEKLY_EXAM | Official weekly form without `official_attempt_id` (or a prior missed week) |
| CHECKPOINT | Required mid-week checkpoint unfinished |

### RequiredExamSeverity

| Value | Meaning |
|-------|---------|
| DUE | Still within the window; nudge |
| MISSED | Week ended without completion (weekly / checkpoint) |
| INCOMPLETE | Diagnostic gate still open (includes expired attempts that require retake) |

## Service

`RequiredExamNoticeService`:

- `listOutstanding(userId)` — if diagnostic incomplete, returns one `DIAGNOSTIC` / `INCOMPLETE` notice (with resumable `attemptId` when present). Otherwise maps weekly regimen dashboard state into weekly / checkpoint notices.
- `sweepDiagnosticFollowUps(userId)` — for `USER` with an active grant, incomplete diagnostic, and delay elapsed (`required.diagnostic.followup.after.days` from redeem / `created_at`), sends `DIAGNOSTIC_DUE` (and `DIAGNOSTIC_ABANDONED` after an expired diagnostic attempt) via `MailService.sendDiagnosticFollowUp` + `UserFollowUpDao` at most once per kind.

## Persistence note

Email dedupe for diagnostic (user-scoped) lives in `user_follow_ups` + `UserFollowUpKind`. Week-scoped weekly / checkpoint dedupe remains in `regimen_follow_ups` + `FollowUpKind`. Bodies still go through `email_outbox` via `MailService`.

See [feature overview](../features/required-exam-notifications/overview.md).
