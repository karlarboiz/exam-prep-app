# Required exam notifications — flow

**Primary routes (existing):** `/user/diagnostic`, `/user/dashboard`, `/user/weekly`, `/user/checkpoint`  
**Proposed services:** aggregator `RequiredExamNoticeService` + existing `MailService` / `FollowUpMailJob`  
**Pages:** [diagnostic](../../pages/user/diagnostic.md), [dashboard](../../pages/user/dashboard.md)

## Detection matrix

| Notice kind | Outstanding when | Due (nudge) | Missed / incomplete escalation |
|-------------|------------------|-------------|-------------------------------|
| `DIAGNOSTIC` | `users.diagnostic_completed_at` is null and an active diagnostic exam exists | After `required.diagnostic.followup.after.days` from grant redeem (fallback: user `created_at`) | Any `EXPIRED` / abandoned diagnostic attempt still leaves the gate open — keep in-app “retake required”; optional second email kind `DIAGNOSTIC_ABANDONED` once after first expiry (v1 can ship due-only + strong in-app copy) |
| `WEEKLY_EXAM` | Current (or rolled) week has no `official_attempt_id` | Existing `WEEKLY_EXAM_DUE` | Existing `WEEKLY_EXAM_MISSED` when week is `MISSED` / past `week_end` |
| `CHECKPOINT` | Official exam done, checkpoint required by bank rules, no completed/expired checkpoint | Existing `CHECKPOINT_DUE` | Existing `CHECKPOINT_MISSED` |

Resolve notices in that priority order when stacking in-app: diagnostic first (if somehow shown alongside others later), then weekly exam, then checkpoint.

## Happy path — in-app

```
Login / register as USER with active grant
  → if diagnostic incomplete
       DiagnosticFilter → /user/diagnostic
       show continue / retake notice (required placement)
  → else /user/dashboard
       RequiredExamNoticeService.listOutstanding(userId)
       for each notice → alert + primary CTA
       existing regimen card / optional practice unchanged
```

### Dashboard notice shape

Each outstanding item sets request attributes (or a `List<RequiredExamNotice>`):

| Field | Example |
|-------|---------|
| kind | `WEEKLY_EXAM` |
| severity | `DUE` or `MISSED` |
| titleKey / messageKey | i18n |
| ctaPath | `/user/weekly` |
| emailHint | optional address if a follow-up was already sent |

Use `.alert.alert-warning` for outstanding required work. Prefer one stacked block over separate ad-hoc strings when multiple kinds apply (e.g. missed last week already emailed + checkpoint due).

## Happy path — email

```
Dashboard resolve OR FollowUpMailJob sweep
  → for each USER with active grant
       evaluate diagnostic due (new)
       evaluate weekly / checkpoint follow-ups (existing)
       MailService → email_outbox (+ SMTP if configured)
       persist dedupe row
```

### Proposed email kinds

| Kind | Scope key | Body CTA |
|------|-----------|----------|
| `DIAGNOSTIC_DUE` | `user_id` | Link to `/user/diagnostic` (absolute app URL) |
| `DIAGNOSTIC_ABANDONED` (optional v1.1) | `user_id` | Same — retake after expiry |
| `WEEKLY_EXAM_DUE` | `regimen_id` | Existing → `/user/weekly` |
| `WEEKLY_EXAM_MISSED` | `regimen_id` | Existing |
| `CHECKPOINT_DUE` | `regimen_id` | Existing → `/user/checkpoint` |
| `CHECKPOINT_MISSED` | `regimen_id` | Existing |

Dedupe: extend `FollowUpKind` **or** introduce a generalized `required_exam_notices` / `user_follow_ups` table for user-scoped kinds while keeping `regimen_follow_ups` for week-scoped kinds. Prefer the smallest schema change that preserves uniqueness.

## Error / skip rules

| Condition | Behavior |
|-----------|----------|
| No email on user | Skip mail; still show in-app |
| Grant expired / revoked | Skip mail; quiz routes stay gated / expired page |
| No active diagnostic exam configured | In-app diagnostic unavailable page (existing); no `DIAGNOSTIC_DUE` spam |
| Checkpoint bank too thin | No checkpoint notice |
| Requirement completed | Drop from list; never re-email that kind for that scope |

## Smoke path (when implemented)

1. Redeem grant → register → logout without finishing diagnostic → wait past diagnostic follow-up delay (or clock-skew test hook) → job/dashboard sweep writes `DIAGNOSTIC_DUE` outbox row; login still lands on `/user/diagnostic` with required copy.
2. Complete diagnostic → dashboard shows weekly exam as required CTA; after follow-up delay without submit → `WEEKLY_EXAM_DUE` email + dashboard hint (existing behavior, still covered).
3. Miss the week → `MISSED` alert + `WEEKLY_EXAM_MISSED` email (existing).
4. Finish weekly, leave checkpoint unfinished when required → checkpoint due/missed notices (existing).
5. Optional practice only → **no** required notice for practice exams.
6. Expired grant → no new required emails; `/user/subscription-expired` has no start-exam CTA.

## Acceptance checklist

- [ ] Actor / routes / out of scope recorded in overview
- [ ] Outstanding required exams are detectable without scanning optional practice
- [ ] In-app list uses existing alert / hint / button classes
- [ ] Email dedupe is one-per-kind-per-scope
- [ ] Feature-tracker row moves to Done after code lands
- [ ] Tagalog + English message keys added for new copy
