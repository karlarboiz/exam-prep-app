# User dashboard

**Path:** `WEB-INF/jsp/user/dashboard.jsp`  
**Route:** `/user/dashboard`  
**Servlet:** `DashboardServlet`

Primary card is **this week’s regimen** (start / continue official exam, study plan, review, optional checkpoint). Subject list and **optional practice** sit in `.grid-2`. Practice CTAs open exam start options (`/user/exam?examId=`) so the examinee can choose when answers are revealed. Recent attempts stay full width below. Study-plan scores and recent-attempt tables use `.data-table` and stack into labeled rows at ≤768px.

## Required-exam notices

`DashboardServlet` loads `RequiredExamNoticeService.listOutstanding(userId)` into request attribute `requiredNotices`. The JSP stacks each notice above the week card as `.alert.alert-warning` with:

- Message keys `requiredNotice.diagnostic.*` / `requiredNotice.weekly.*` / `requiredNotice.checkpoint.*` (by kind + severity)
- Primary CTA from `ctaPath` labeled with `requiredNotice.cta.*`
- Optional `.hint` when `followUpSent` (`dashboard.followUpDiagnostic`, `dashboard.followUpDiagnosticAbandoned`, or existing weekly/checkpoint follow-up keys)

Optional practice never appears in this list. When a weekly-miss notice is already in `requiredNotices`, the legacy `dashboard.missedWeek` banner is suppressed to avoid duplicate alerts; other week-card follow-up hints remain.
