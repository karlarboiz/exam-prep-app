# Placement diagnostic page

**Path:** `WEB-INF/jsp/user/diagnostic.jsp`  
**Route:** `/user/diagnostic`  
**Feature:** [diagnostic flow](../../features/diagnostic/flow.md)

## Intro

On a fresh attempt, an `.intro-modal` covers the page for up to **10 seconds** (or until **Start now**): what the diagnostic is, timing rules, that unfinished/expired attempts require a retake, and that leaving the page after start is recorded. After begin, the exam shell is interactive, dual timers start, and leave tracking is enabled. Intro-period tab changes are not logged.

The intro always surfaces required-exam copy via `.alert.alert-warning`:

| State | Request | Message key |
|-------|---------|-------------|
| Incomplete (first sitting) | no `retake` | `requiredNotice.diagnostic.incomplete` |
| Retake after expire / abandon | `?retake=1` | `requiredNotice.diagnostic.retake` |

`DiagnosticServlet` sets `requiredNoticeMessageKey` accordingly. The hard gate (`DiagnosticFilter`) is unchanged — incomplete diagnostics still cannot reach `/user/dashboard`.

## Exam UI

One question at a time with Previous / Next, per-question and overall timers (same UX as take-exam). Questions are itemized by CSE **section** (subject): header `.exam-section` and per-card `.exam-section-label` update as the examinee moves between Verbal, Numerical, and the other subtests. Submit confirms then posts to `/user/diagnostic`.
