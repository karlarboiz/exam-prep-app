# User dashboard

**Path:** `WEB-INF/jsp/user/dashboard.jsp`  
**Route:** `/user/dashboard`  
**Servlet:** `DashboardServlet`

Primary card is **this week’s regimen** (start / continue official exam, study plan, review, optional checkpoint). Subject list and **optional practice** sit in `.grid-2`. Practice CTAs open exam start options (`/user/exam?examId=`) so the examinee can choose when answers are revealed. Recent attempts stay full width below. Study-plan scores and recent-attempt tables use `.data-table` and stack into labeled rows at ≤768px.

Missed-week notice uses `.alert.alert-warning`. When a follow-up email has been sent, a `.hint` under that alert or on the week card names the address (`dashboard.followUpExam`, `dashboard.followUpExamMissed`, `dashboard.followUpCheckpoint`, `dashboard.followUpCheckpointMissed`). Practice exams do not replace the official week score.

**Planned:** stacked required-exam notices (weekly + checkpoint, unified copy) per [required exam notifications](../../features/required-exam-notifications/overview.md). Optional practice must not appear in that list.
