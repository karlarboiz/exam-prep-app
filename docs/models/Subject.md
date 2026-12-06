# Subject

**Source:** `com.examprep.model.Subject`

| Field | Type | Notes |
|-------|------|-------|
| id | Long | Primary key |
| name | String | Display name |
| description | String | Optional detail |
| professional | boolean | Visible on Professional exam track (`is_professional`) |
| subProfessional | boolean | Visible on Sub-Professional exam track (`is_sub_professional`) |

Subjects are the CSE **categories / subtests**. They group questions and exams. At least one level flag must be true for students on that track to see the subject (and its practice exams) on the dashboard.

Lists used for sampling and admin pickers are sorted with `CseSubjectOrder` (not alphabetically): Verbal Ability → Numerical Ability → Analytical Ability → Clerical Ability → General Information → General Knowledge → other names.

Philippine 1987 Constitution content is a **topic under General Information**, not its own subject (aliases still rank with GI if someone creates that name).

## Seed

`schema.sql` seeds the five CSE subjects plus a **General Knowledge** demo bank (both tracks). Analytical is Professional-only; Clerical is Subprofessional-only.

## Import

Excel question import creates missing subjects with **both** flags `TRUE` by default, or uses optional `is_professional` / `is_sub_professional` columns. Re-import updates an existing question when subject + prompt match — see [question-import](../features/question-import/overview.md).

## Legacy repair

On schema init, subjects with both flags `FALSE` are updated to both `TRUE` so older import-created subjects reappear on dashboards.
