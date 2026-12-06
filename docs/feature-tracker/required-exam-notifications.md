# Required exam notifications

In-app + email notices when a student still owes a **required** exam (diagnostic, weekly official, checkpoint). Spec extends today’s weekly follow-ups; optional practice is never treated as required.

Depends on diagnostic gate, weekly regimen, `email_outbox` / `MailService`, and `FollowUpMailJob`.

| Feature | Status | Notes |
|---------|--------|-------|
| Feature spec (overview + flow + model notes) | Done | Docs under `docs/features/required-exam-notifications/` |
| In-app stacked required-exam notices (dashboard + diagnostic copy) | Done | `requiredNotices` on dashboard + diagnostic required copy; `.alert-warning` CTAs |
| Diagnostic due (and optional abandoned) email | Done | `user_follow_ups` + `MailService.sendDiagnosticFollowUp`; delay via `required.diagnostic.followup.after.days` |
| Unify notice detection behind one service / DTO | Done | `RequiredExamNoticeService` + `RequiredExamNotice` / kind / severity |
| Extend FollowUpMailJob sweep for diagnostic kinds | Done | Incomplete diagnostic USERs swept; weekly path unchanged |
| i18n keys (EN + TL) for required-notice copy | Done | `requiredNotice.*` + `dashboard.followUpDiagnostic*` |
| Tests for notice list + diagnostic mail dedupe | Done | `RequiredExamNoticeServiceTest`, `UserFollowUpDaoTest`, `DiagnosticFollowUpMailTest` |
