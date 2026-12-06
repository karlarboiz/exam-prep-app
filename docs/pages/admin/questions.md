# Admin questions page

**Path:** `WEB-INF/jsp/admin/questions.jsp`  
**Route:** `/admin/questions`  
**Feature:** [admin-questions](../../features/admin-questions/overview.md)

Question bank management: prompt, A–D options, correct answer, difficulty, optional explanation, subject and batch filters.

Subject and batch selects auto-submit the GET filter form via `js/admin-questions.js` (CSP `script-src 'self'` — no inline `onchange`). The same script handles delete confirm, batch-delete toolbar, edit-form image preview, and option-letter drag-and-drop.

The bank table has a checkbox column (header select-all) and a **Delete selected** toolbar (`.col-check`, `.bank-toolbar`). Individual row delete remains. Empty filter results use `.empty-state`. After a batch delete, a success alert reports the count.

The edit form lists options in `.option-order-list` rows (grip `.option-drag-handle`, letter, text). Dragging (or ArrowUp / ArrowDown on the handle) reassigns A–D; the correct-option select follows the option text.

Excel:

- Upload via `POST` `action=import` (multipart). The batch label field defaults to **`cse-import-YYYY-MM-DD`** (today). Matching batch + subject + prompt **updates** the existing row; other batches are not touched.
- `GET ?action=template` downloads a sample `.xlsx`.
- `GET ?action=export` downloads the current bank (honors the subject and batch filters).

The question table and edit form show each item’s batch (or Unlabeled). Manual edit does not change the batch label. On small screens the bank table stacks into labeled rows.

See [question-import](../../features/question-import/overview.md).
