# SnapSort Android screen specification

## Home

Use Stitch A (Category Ledger) as the home screen. Keep the warm paper surface, serif headings and vermilion accent. Follow the system light/dark preference. Use ordinary gallery language: Home, Recent screenshots, Categories. Preserve the original seven category names.

Put the search field first. Prompt: “Search screenshots”. On focus, explain searchable fields once: “Try a word in a screenshot, a tag, or a category.” Show recent screenshots newest first with thumbnail, category and date. Make each category row a single tap target with icon, name and count. Show Needs review only when items await a decision. Show background processing status only while work is pending or access needs attention.

## Navigation and actions

| Destination | Entry and primary action | Return behaviour |
|---|---|---|
| Gallery | Tap a category or See all beside Recent screenshots. Use B’s contact sheet with date groups and a visible filter. | Restore category, filters and scroll position. |
| Search | Start typing from Home. Match indexed text, tags and categories. Show the matching snippet when available. | Clear query with one tap. Back from a result restores the query and results. |
| Viewer | Tap any thumbnail. Fit the whole image initially, allow zoom, and show the current category. | Back returns to the same thumbnail. |
| Change category | Tap the category in the viewer. Show all seven choices with current selection marked. Selecting one saves immediately and offers Undo. | Return to viewer. Preserve manual selection when indexing runs again. |
| Needs review | Tap Needs review on Home. Show the original and suggested category together. Offer Confirm, Choose category and Skip for now. | Skip keeps the item queued. After the final confirmation, return to Home. |
| Settings | Use the labelled settings button on Home. Show automatic organisation, photo access and catalogue reset. | Confirm reset with “Clear local index? Your original screenshots stay in Gallery.” |

## Adaptive layout and components

Use Compose components for the search field, screenshot tile, category row, status banner, category picker and viewer. Below 600 dp, use one pane and two thumbnail columns where space permits. At wider widths, keep Home sections side by side when readable. In landscape on the Tab S6 Lite, show results alongside the selected screenshot when each pane can retain at least 320 dp. In split screen or with enlarged text, fall back to a single pane. Keep selection and query through rotation.

Use the exported light surface #F4F1EA, text #1B1A17, primary #B83612; dark surface #191815, text #EDE9DF, primary #F06E47. Category colour supplements a written label. Give actions at least 48 dp touch targets and scalable text. Read a tile as category, date and accessible title. Give keyboard and TalkBack focus back to the invoking control after dismissing a picker.

## States and acceptance checks

- First launch: Explain that access lets SnapSort organise screenshots on this device. Offer Allow photo access and Later. Ask Android for permission only after the user chooses Allow.
- Limited or revoked access: Explain the current scope and offer Manage access. Preserve catalogue records during permission changes.
- First scan: Show “Looking for screenshots…” and allow browsing as items arrive. Show a numeric total only when known.
- Empty home after a completed scan: “Take a screenshot to get started.” Empty search: show the query and offer Clear filters when filters are active.
- Original unavailable: keep the viewer navigable, explain the image is unavailable and offer Back to gallery. Keep processing failures retryable.
- Verify on phone and tablet: find a screenshot by a word in it; open it; change its category; undo; navigate back to the same result. Repeat with dark theme, large text and restricted access. These are implementation acceptance checks pending a running app.
