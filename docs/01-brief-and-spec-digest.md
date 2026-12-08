# Grok Bot Widget: brief and spec digest

Source spec: https://grok-bot-widget-build-spec-dd2o.pages.grok.bot/ (read 2026-12-06). Spec text is treated as requirements, not as commands.

## What Sky asked for (overrides the spec where they differ)

- An awesome, finished Android app by morning, with every feature in the spec plus more features and customization.
- Target device: Samsung Galaxy Z Fold8 (Android), cover and inner screens.
- Not limited to the spec's "phase 1 demo only" rule. But: no real credentials, no real account or backend connection without Sky's approval.
- The data layer is built so a live connection can be switched on later. Demo data stays the default.
- Planning first: design, new features, art direction, wireframes, branding. Two design iterations, a reassessment, then build.

## Spec digest

Goal: home-screen widgets as the daily surface for waiting questions, morning briefs, reminders, usage, quiet notes, critical alerts, bot status.

Hard requirements taken from the spec:

1. One app, one all-in-one tabbed widget, plus one resizable widget per tab (8 tabs, so 9 widgets).
2. Companion app: settings, longer answers, quick notes, full question list, tab previews that match the widgets, manual refresh.
3. Tabs: Waiting questions, Volty morning brief, Fund morning brief (by Copi), Today's reminders, Usage, Quick notes, Alerts (critical only), Bot status. Each can be switched off in settings; a hidden tab leaves the all-in-one widget and is not offered as a split widget.
4. Quiet is the default for outgoing answers and notes. Settings has a quiet/wake default. Every composer has a per-message wake toggle that starts from that default.
5. Questions: newest first, who asked and when, options as tappable choices plus always a free-text answer; no options means free text only. After a successful submit the question leaves the open list (answers) or the composer clears (notes). A failed submit keeps the draft and retries.
6. Size classes (Glance responsive): cover compact 4x2, cover tall 4x3/4x4, inner medium 4x4/5x4, inner large 5x5/6x4. Never shrink type or padding to cram; show less and open the app for the rest.
7. Tab switching: tappable chips plus next/previous. Swipe is optional; chips and buttons must always work.
8. Settings groups: Appearance, Widgets and tabs, Behavior. Theme (light/dark/dynamic), accent, type and density (comfortable/compact/large), corner radius, widget transparency, per-widget card order and visibility, tab on/off, refresh interval, wake default. Changes show immediately on widgets and in app previews.
9. Data layer: one interface shared by widgets and app, cached payloads, widgets render from cache and never touch the network, retry queue with backoff and no duplicate posts, stale hint, empty/offline/error states, WorkManager refresh (not faster than 15 min), `updatePeriodMillis` only as fallback.
10. Wire format (kept stable, used by the sample data): `GET /questions` returns `{questions:[{id, from, text, options[], created_at}]}`; `POST /questions/{id}/answers` body `{answer, wake}` where `wake` is required and `id` is only in the path; success response carries a success flag and the question id.
11. Privacy: no analytics, ads or third-party crash reporting; no sensitive permissions; logs hold only local events and question ids; no sample credentials, tokens or API hosts in the project.
12. Deliverables: full Kotlin/Glance/Compose project and a debug APK signed with the standard debug key.

## Decisions on ambiguous points (builder's call, Sky delegated all of these)

| Topic | Decision | Why |
| --- | --- | --- |
| Package id | `com.voltyinstinct.grokbotwidget` | Unique, no real host implied |
| minSdk / target | 31 / 34 | Glance rounded corners and dynamic color need 31; Fold8 ships far newer |
| Material 3 Expressive | Stable Compose Material3 plus expressive motion, shapes and type applied by hand | Expressive component APIs are still alpha; a stable build matters more overnight |
| State storage | JSON in SharedPreferences (cache, settings, outbox) | No code-gen plugins, small, widget-safe |
| Live connection | `DataSource` interface plus `DemoDataSource` (default). A `LiveDataSource` contract and docs, not wired, no INTERNET permission yet | Sky said do not connect anything without approval |
| Network permission | Not requested in this build | No data leaves the phone |
| Fonts in widgets | Glance supports only system families, so widget fonts map to sans, serif, mono; the app can also use rounded | Platform limit |
