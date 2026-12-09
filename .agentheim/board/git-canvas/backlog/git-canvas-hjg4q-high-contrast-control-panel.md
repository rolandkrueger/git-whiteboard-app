---
id: git-canvas-hjg4q
title: Extend the high-contrast mode to the control panel (tabs, buttons, inputs, reflog list, dialogs)
status: backlog
type: feature
context: git-canvas
created: 2026-12-09
completed:
depends_on: [git-canvas-q931w]
blocks: []
tags: [high-contrast, accessibility, projector, style]
related_adrs: []
related_research: []
prior_art: [git-canvas-hknw8]
---

## Why
After the canvas (git-canvas-q931w), the control panel should also stay readable on a weak
projector and be accessible. The builder chose to do the canvas first and the panel second.

## What
When "High contrast" is on, the Bulma control panel switches to a high-contrast look as well
(for example via a CSS class on the root element): stronger text and border contrast, clear
focus indicators, active tab and disabled buttons recognisable without colour, reflog
selection and hover clearly visible, dialogs readable.

## Acceptance criteria
- [ ] One checkbox (from git-canvas-q931w) switches canvas and control panel together.
- [ ] Text and interactive elements in the panel reach a WCAG contrast of at least 4.5:1 in
      high-contrast mode (checked with a contrast tool or automated check, result recorded).
- [ ] Active tab, focused control, disabled buttons and the selected reflog entry are
      recognisable without relying on colour alone.
- [ ] The manual's high-contrast section covers the control panel.

## Notes
- Left in backlog: the exact panel elements and Bulma override approach need a look at the
  panel once the canvas mode exists. Refine after git-canvas-q931w is done.
