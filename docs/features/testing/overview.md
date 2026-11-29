# Automated tests

Unit/integration tests live under `src/test/java` and run with JUnit 5 via Maven Surefire.

```bash
mvn test
```

CI (`.github/workflows/ci.yml`) runs `mvn -B package`, which includes tests.

## Approach

- `DatabaseManager.reinitForTesting()` spins up an isolated in-memory H2 database and re-runs `schema.sql` (including seed subjects/exams).
- `DatabaseTestSupport` resets the DB before each test method.

## Coverage focus (High-priority flows)

| Area | Test class |
|------|------------|
| Access grant create / redeem / revoke / active access | `AccessGrantServiceTest` |
| Auth login / register / JWT / admin user guards | `AuthServiceTest` |
| Admin user role / exam level / delete guards | `AuthServiceTest` |
| Logged-in password change | `AuthServiceTest` |
| Profile username / email edit | `AuthServiceTest` |
| Seed subject visible on both exam levels | `SubjectDaoTest` |
| Attempt `isDiagnostic` joined from exam | `AttemptDaoTest` |
| Suspect leave flag rules | `BehaviorIntegrityTest` |
| Leave ingest, intro ignore, summary | `BehaviorTrackingServiceTest` |
| Import creates leveled subjects | `QuestionImportServiceTest` |
| Import rejects both-false level flags | `QuestionImportServiceTest` |
| Import upsert / template / export round-trip | `QuestionImportServiceTest` |
| CLI/ad-hoc bank export (filters + file write) | `QuestionExportServiceTest` |
| Question batch delete | `QuestionDaoTest`, `AdminServiceTest` |
| Week clock / quotas / official lock / missed week / follow-up mail | `WeekClockTest`, `QuestionSamplerTest`, `WeeklyRegimenServiceTest` |
| Tagalog / English message bundles | `MessagesTest`, `LocaleSupportTest` |
| n8n question / analyze send + audit | `N8nServiceTest` |
| Google Drive folder list + selected ids | `GoogleDriveServiceTest`, `N8nServiceTest` |
| Google Drive OAuth connect / disconnect | `GoogleOAuthServiceTest` |
