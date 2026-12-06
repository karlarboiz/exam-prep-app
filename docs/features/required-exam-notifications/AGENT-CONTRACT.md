# Required exam notifications — agent contract

Conflict-avoidance rules for parallel implementation agents. **Do not edit files outside your ownership list.** Read other files as needed. Prefer matching existing `com.examprep` patterns.

Base branch for all agents: `cursor/required-exam-notifications-spec-27db` (spec already merged there).

## Shared API contract (implement against this)

### Persistence

Table `user_follow_ups`:

| Column | Type |
|--------|------|
| id | BIGINT identity PK |
| user_id | BIGINT NOT NULL → users(id) CASCADE |
| kind | VARCHAR(30) NOT NULL (`DIAGNOSTIC_DUE`, `DIAGNOSTIC_ABANDONED`) |
| sent_at | TIMESTAMP NOT NULL |
| UNIQUE (user_id, kind) |

Config: `required.diagnostic.followup.after.days=1` in `app.properties`.

### Types

- `UserFollowUpKind`: `DIAGNOSTIC_DUE`, `DIAGNOSTIC_ABANDONED`
- `RequiredExamKind`: `DIAGNOSTIC`, `WEEKLY_EXAM`, `CHECKPOINT`
- `RequiredExamSeverity`: `DUE`, `MISSED`, `INCOMPLETE`
- `RequiredExamNotice`: fields `kind`, `severity`, `ctaPath`, `regimenId`, `attemptId`, `followUpSent`, `followUpEmail` (+ getters/setters)

### Service

`RequiredExamNoticeService`:

- `List<RequiredExamNotice> listOutstanding(long userId)` — priority diagnostic → weekly → checkpoint; never includes optional practice
- `void sweepDiagnosticFollowUps(long userId)` — send due/abandoned email once via `MailService` + `UserFollowUpDao` when grant active and diagnostic incomplete

`MailService`:

- `boolean sendDiagnosticFollowUp(User user, UserFollowUpKind kind)` — outbox (+ SMTP); CTA `/user/diagnostic`; no regimen id

`FollowUpMailJob.runOnce`:

- Keep existing weekly sweep for diagnostic-complete users
- **Also** sweep incomplete-diagnostic USERs with active grants via `RequiredExamNoticeService.sweepDiagnosticFollowUps`

### i18n keys (exact names)

```
requiredNotice.diagnostic.incomplete
requiredNotice.diagnostic.retake
requiredNotice.weekly.due
requiredNotice.weekly.missed
requiredNotice.checkpoint.due
requiredNotice.checkpoint.missed
requiredNotice.cta.diagnostic
requiredNotice.cta.weekly
requiredNotice.cta.checkpoint
dashboard.followUpDiagnostic
dashboard.followUpDiagnosticAbandoned
```

## Ownership (exclusive write access)

| Agent | May create/edit only |
|-------|----------------------|
| A schema-dao | `schema.sql`, `app.properties`, `UserFollowUpKind.java`, `UserFollowUpDao.java`, `docs/models/UserFollowUp.md` (new) |
| B service-dto | `RequiredExamKind.java`, `RequiredExamSeverity.java`, `RequiredExamNotice.java`, `RequiredExamNoticeService.java`, update `docs/models/RequiredExamNotice.md` |
| C mail-job | `MailService.java`, `FollowUpMailJob.java` only |
| D in-app-ui | `DashboardServlet.java`, `DiagnosticServlet.java`, `dashboard.jsp`, `diagnostic.jsp`, `docs/pages/user/dashboard.md`, `docs/pages/user/diagnostic.md` |
| E i18n | `messages.properties`, `messages_tl.properties` only (add the keys above; do not reorder unrelated blocks more than necessary) |
| F tests | **New** files under `src/test/java/...` only: `RequiredExamNoticeServiceTest.java`, `UserFollowUpDaoTest.java`, and/or `DiagnosticFollowUpMailTest.java`. Do not edit existing test classes |

## Forbidden for all agents

- Do not change weekly scoring, diagnostic hard-gate rules, or optional practice flows
- Do not edit `WeeklyRegimenService.java` unless absolutely required; prefer reading its public dashboard/follow-up flags from existing types
- Do not create a second CSS file or new frameworks
- Do not open/merge PRs; commit on your worktree branch and push it
- Do not touch another agent’s ownership list even for “small fixes”

## Done criteria per agent

- Compiles as far as your owned files allow (`mvn -B -DskipTests compile` preferred; tests agent runs `mvn -B test` for its new tests)
- Short commit message describing the slice
- Push branch `cursor/req-notice-<letter>-27db` (A–F)
- Final reply: branch name, files changed, anything blocked by a missing dependency from another agent
