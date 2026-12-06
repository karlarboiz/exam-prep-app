# Required exam notifications

**Purpose:** Tell the student clearly when a **required** exam is still outstanding — placement diagnostic, this week’s official weekly exam, or a mid-week checkpoint — so they know what they must answer next and can jump straight into it.

**Status:** Spec only (Pending). Tracker: [required-exam-notifications](../../feature-tracker/required-exam-notifications.md).

**Builds on:** [diagnostic](../diagnostic/overview.md) hard gate, [weekly regimen follow-ups](../weekly-regimen/overview.md) (`regimen_follow_ups` + `FollowUpMailJob` + dashboard hints).

## One-sentence goal

A signed-in student with an active grant always sees (and, when away, is emailed about) every unfinished **required** exam, with one primary CTA per notice.

## Actor

| Actor | Role |
|-------|------|
| `USER` | Receives in-app notices and follow-up email for their own required work |
| `ADMIN` | No new screens in v1 (admin already manages content / grants) |
| Anonymous / funnel | Out of scope |

## What already ships (do not rebuild)

| Capability | Where |
|------------|--------|
| Incomplete diagnostic hard-gates `/user/**` | `DiagnosticFilter` → `/user/diagnostic` |
| Missed weekly week → `MISSED` + dashboard warning | `WeeklyRegimenService` + `dashboard.jsp` |
| Email due / missed for weekly exam + checkpoint | `FollowUpKind`, `regimen_follow_ups`, `MailService`, `FollowUpMailJob` |
| Dashboard hint naming the emailed address | `dashboard.followUp*` messages |

## Gaps this feature closes

1. **Diagnostic has no away-from-app nudge** — register/login can leave a student stuck on an incomplete or expired diagnostic with no email follow-up if they stop visiting.
2. **In-app surface is fragmented** — weekly miss and follow-up hints exist; there is no single “required work” notice list that also covers diagnostic (before the gate clears) and stacks multiple requirements consistently.
3. **No shared vocabulary** — “required” vs optional practice is implied by dashboard layout only; product language should make required exams explicit.

## Required vs optional

| Kind | Required? | Primary route when outstanding |
|------|-----------|--------------------------------|
| Placement diagnostic | Yes (gate) | `/user/diagnostic` |
| Official weekly exam | Yes (one per week) | `/user/weekly` |
| Mid-week checkpoint | Yes when the bank can support it; otherwise skipped | `/user/checkpoint` |
| Optional practice exams | No | Never notify as required |

## Channels (v1)

1. **In-app notice strip** — on the first authenticated landing the student can use:
   - Incomplete diagnostic: show on `/user/diagnostic` (retake / continue copy) and any future non-gated shell if rules change; after completion, never again for diagnostic.
   - Post-diagnostic: show on `/user/dashboard` as a stacked list of outstanding required items (due and/or missed), each with one CTA.
2. **Email** — extend the existing outbox + SMTP path. One email per kind per subject row (diagnostic per user; weekly/checkpoint per regimen), same dedupe idea as `regimen_follow_ups`.

No SMS, push, or chat integrations in v1.

## Locked rules (proposed)

- Only `USER` with a **non-expired, non-revoked** redeemed grant is notified. Expired/revoked grants skip mail (same as today’s follow-ups) and keep the subscription-expired page (no quiz CTAs).
- Optional practice never appears in required notices.
- Notices are **actionable**: title, short reason (due vs missed / incomplete), and one primary button/link.
- Email is sent at most **once per kind per scope** (user for diagnostic; regimen for weekly/checkpoint). Re-send is not a product action in v1.
- In-app notices remain until the requirement is satisfied or becomes inapplicable (e.g. checkpoint skipped because the bank is thin).
- Diagnostic completion continues to clear via `users.diagnostic_completed_at` only on a **COMPLETED** attempt (unchanged).
- Weekly / checkpoint timing reuses `weekly.followup.after.days` (and short-week midpoint). Diagnostic due uses a dedicated delay from grant redeem / account create (config key below).
- Prefer **extending** `FollowUpMailJob` / `MailService` / dashboard resolve over a second scheduler.

## Configuration (proposed)

| Key | Default | Meaning |
|-----|---------|---------|
| `weekly.followup.after.days` | `3` | Existing — weekly exam / checkpoint “due” point |
| `weekly.followup.interval.hours` | `6` | Existing — background sweep interval |
| `required.diagnostic.followup.after.days` | `1` | Days after redeem (or register) before `DIAGNOSTIC_DUE` email if still incomplete |
| (optional later) `required.notices.inapp.enabled` | `true` | Kill-switch for the stacked in-app list |

## Out of scope (v1)

- Dismiss / snooze that permanently hides a still-required exam
- Admin UI to compose or blast custom reminders
- Notifying about optional practice or study-plan review
- Changing diagnostic hard-gate rules or weekly scoring rules
- Multi-channel digests (one email bundling all kinds) — keep one kind per send for clear CTAs
- Push, SMS, webhooks to external CRM
- Real-time WebSocket banners

## Implementation order (when building)

Follow [PRE-IMPLEMENTATION](../../PRE-IMPLEMENTATION.md):

0. Product notes (this doc + [flow](flow.md)) — **current**
1. Schema + model — generalize follow-up storage or add diagnostic rows (see [RequiredExamNotice](../../models/RequiredExamNotice.md))
2. DAO
3. Service — `RequiredExamNoticeService` (or fold into `WeeklyRegimenService` + `DiagnosticService` with a thin aggregator)
4. Filter — only if a non-dashboard shell must show notices (likely **not** needed; keep filter duties unchanged)
5. Servlet — enrich `DashboardServlet` / diagnostic landing attributes
6. JSP — stacked `.alert.alert-warning` (or a small notice list using existing alert/hint patterns) + i18n keys
7. Seed — not required
8. Docs — mark tracker Done; update diagnostic / weekly-regimen feature docs
9. Smoke — paths in [flow](flow.md)

## Related docs

- [flow](flow.md) — detection matrix, email kinds, UI states
- [diagnostic flow](../diagnostic/flow.md)
- [weekly regimen flow](../weekly-regimen/flow.md)
- [user dashboard page](../../pages/user/dashboard.md)
- [UI guide](../../UI-GUIDE.md) — reuse `.alert-warning`, `.hint`, `.btn-primary`
