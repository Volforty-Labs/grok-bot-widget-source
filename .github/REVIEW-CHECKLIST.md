# Review checklist

Every pull request in this repo follows this short flow. The Volty team's CTO audits merged work on a timer and reverts or files a fix issue if something slips; nobody waits on that audit.

## Before you merge, check that

- [ ] **Scope** matches the linked issue: nothing more, nothing less.
- [ ] **CI is green** on the latest commit (the `pr-ci` checks: secret scan, build, unit tests). Lint is report-only for now. If CI is red, fix it yourself and push again.
- [ ] **Tests** are added or updated when logic changes.
- [ ] **No unrelated files** (no stray builds, APKs, logs, local configs or experiments).
- [ ] **No secrets, keys or personal data**: no tokens, passwords, keystores, `.env` or `local.properties` values, real names, emails, phone numbers, health or location data. Use fictional sample data in tests and screenshots.

## Then review and merge

1. **Self-review**: post one PR comment with the five boxes above ticked and a one-line summary.
   Or the other Instinct reviews it: GitHub review **Approve** on the latest commit, or **Request changes** with the exact fix needed.
2. **Merge it yourself** (squash merge) once CI is green and the review is in. A review from the other Instinct is welcome but never required; don't wait for it.
3. If a review requests changes, fix them (or reply why not) before merging.

## Always

- Never approve your own PR through the GitHub review button; self-review is the PR comment above.
- If anything secret or personal was ever pushed, even on a branch, don't merge. Add the `hold` label and say so in the PR, without repeating the value.
- Docs-only changes skip the build step in CI; the secret scan still runs.
