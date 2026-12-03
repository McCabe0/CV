# Ticket: A kanban board on GitHub Projects

Written 2026-12-03. Parked: not started.

## Summary

Track the work on a GitHub Projects board instead of only in `ROADMAP.md`. Each card is an issue in this
repo, and a card moves to Done by itself when its PR merges. We don't need Jira for this.

## 1. Install `gh` and sign in (you)

```
winget install GitHub.cli
"C:\Program Files\GitHub CLI\gh.exe" auth login --scopes project
```

The board needs the `project` scope; a plain `gh auth login` doesn't include it.

## 2. Create the board (Claude)

- A project called "Skill2Career" on McCabe0, linked to `McCabe0/CV`.
- Status columns: Backlog → Ready → In progress → Review → Done.
- Labels: `product`, `polish`, `platform`, `throughput`, `parked`, matching the sections of
  `ROADMAP.md`.

## 3. Turn the roadmap into issues (Claude)

- One issue per unticked roadmap item. Each issue's text comes from the roadmap and links its ticket file
  if it has one.
- Starting columns:
  - **My CVs:** Review, with its PR opened.
  - **More job sources:** Backlog, labelled `parked`.
  - **Notifications, per-user CV limits, the LLM rate limiter and longer backoff:** Ready.
  - **Everything else:** Backlog.

## 4. Add the Board view (you, one click)

GitHub's API can't create views. Open the project, choose **New view → Board**, and group it by Status.
The built-in automations that move a card to Done when its issue closes or its PR merges are on by
default.

## Day to day

- Pick a card from Ready and move it to In progress. Name the branch after the issue, e.g.
  `feat/12-notifications`.
- The PR description says `Closes #12`, and the card moves to Review.
- When the PR merges, the issue closes and the card goes to Done by itself.
- `ROADMAP.md` keeps the big picture and the suggested order. Its checkboxes become links to the issues.
