# Required exam notifications

In-app + email notices when a student still owes a **required** exam (diagnostic, weekly official, checkpoint). Spec extends today’s weekly follow-ups; optional practice is never treated as required.

Depends on diagnostic gate, weekly regimen, `email_outbox` / `MailService`, and `FollowUpMailJob`.

| Feature | Status | Notes |
|---------|--------|-------|
| Feature spec (overview + flow + model notes) | Done | Docs under `docs/features/required-exam-notifications/` |
| In-app stacked required-exam notices (dashboard + diagnostic copy) | Pending | Reuse `.alert-warning` / `.hint`; CTA to `/user/diagnostic`, `/user/weekly`, or `/user/checkpoint` |
| Diagnostic due (and optional abandoned) email | Pending | New user-scoped dedupe; delay via `required.diagnostic.followup.after.days` |
| Unify notice detection behind one service / DTO | Pending | Proposed `RequiredExamNoticeService` + `RequiredExamNotice` |
| Extend FollowUpMailJob sweep for diagnostic kinds | Pending | Keep existing weekly / checkpoint kinds |
| i18n keys (EN + TL) for required-notice copy | Pending | Mirror `dashboard.followUp*` style |
| Tests for notice list + diagnostic mail dedupe | Pending | Alongside `WeeklyRegimenServiceTest` / mail tests |
