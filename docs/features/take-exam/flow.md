# Take Exam

**Route:** `/user/exam`  
**Servlet:** `TakeExamServlet`  
**Service:** `ExamService`  
**Pages:** [take-exam.jsp](../../pages/user/take-exam.md), [exam-start.jsp](../../pages/user/exam-start.md)

## Flow

```
GET ?examId=N
  → if IN_PROGRESS exists → redirect ?attemptId=…
  → else show answer-feedback options (exam-start)

POST action=start
  → answerRevealMode = AFTER_EACH | AFTER_EXAM
  → startExam (create attempt with mode; reuse IN_PROGRESS if any)
  → redirect ?attemptId=N

GET ?attemptId=N
  → if not IN_PROGRESS or expired → redirect to result
  → else show questions + timer (+ per-item feedback UI when AFTER_EACH)

POST action=answer
  → saveAnswer for one question
  → AFTER_EACH + ajax → JSON { correct, selectedOption, correctOption, correctText, explanation }
  → otherwise ajax → 204

POST action=behavior
  → record LEAVE/RETURN for the current question (CSRF, owner, IN_PROGRESS)
  → JSON `{ recorded, leaveCount, suspectLeaveCount }`

POST action=submit
  → submitExam with all answers
  → persist an attempt_answers row for every exam question
       blank / missing → selected_option NULL, is_correct false
  → redirect /user/result?attemptId=N
```

## Answer reveal

- Chosen once when starting a **new** practice attempt. Resume does not re-prompt.
- **AFTER_EACH** — options lock after a selection; correct/incorrect panel (and explanation when present) appears under the item. Resume reloads feedback for already-answered items.
- **AFTER_EXAM** — no in-exam reveal; [result](../results-history/result.md) shows the full review (unchanged).
- Correct options are not embedded in the take-exam page for unanswered items; AFTER_EACH feedback is returned only after save.

## UI timing

- Shows one question at a time; Previous / Next allowed.
- Per-question budget: `max(1, (durationMinutes × 60) / questionCount)` seconds; remaining time is preserved per question when navigating.
- Question timeout auto-advances; on the last question it auto-submits.
- Overall deadline (`startedAt + durationMinutes`) still forces submit.

## Rules

- Only the owning user may view/submit the attempt (403 otherwise).
- Exam must be `active` to start.
- Diagnostic exams (`is_diagnostic`) are **not** started via this route — use [diagnostic](../diagnostic/overview.md). `findActive()` excludes them from the dashboard list.
- Questions come from `exam_questions` (fixed set). Practice saves reorder selected items into **CSE subtest blocks** via `CseSubjectOrder` (Verbal → Numerical → Analytical → Clerical → General Information → other).
- While taking the exam, the UI shows the current **section** (subject / category) in the header and on each question card — same pattern on weekly, checkpoint, and diagnostic.
- Duration: `startedAt + durationMinutes`. Past deadline marks `EXPIRED` and still scores saved answers.
- Score = (correct answers / total questions) × 100, 2 decimal places.

Philippine Constitution items belong under **General Information** (not a separate subject). See [CSE question blueprint](../../content/cse-question-blueprint.md).
