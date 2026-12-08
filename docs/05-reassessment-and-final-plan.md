# Design v3: reassessment, cuts, and the build plan

Reviewing v2 against: spec hard requirements, Glance platform limits, a 2-core 2 GB build box, and about 8 hours.

## Checks against the spec

| Spec requirement | v2 covers it | Notes |
| --- | --- | --- |
| 9 widgets | yes | One shared renderer, nine thin providers |
| Chips plus prev/next, no swipe dependence | yes | No swipe at all; Glance cannot do it reliably |
| Never shrink type or padding on cover | yes | Cover shows fewer items, same type |
| Quiet default plus per-message toggle | yes | Plus night guard on top |
| Failed submit keeps draft and retries | yes | Outbox with backoff and idempotency key; no duplicate on retry |
| Stale hint, empty, offline, error | yes | Demo scenarios make each one testable |
| Per-widget card order and visibility | yes | Up/down arrows |
| Refresh interval applies in demo | yes | Interval drives simulated refresh and WorkManager period; floor 15 min |
| No sensitive permissions, no network | yes | Manifest has none of INTERNET, location, contacts |

## Platform limits found, and what changed

1. Glance cannot animate or swipe. Motion lives in the app only. Done.
2. Glance text styles allow only system font families and one weight set. Widget font choice reduced to Sans, Serif, Mono.
3. Glance has no checkboxes with custom drawing at arbitrary sizes. Use `CheckBox`-free approach: a circle drawable image plus click action.
4. Glance sparkline: no canvas. Draw it as a row of Box bars. Good enough and reads clearly.
5. Compose text fields cannot live in a widget. Free text always opens the app. The Notes widget makes this one tap straight into a focused composer.
6. Glance `LazyColumn` has no stable item animations. The widget shows a fixed number of rows by size class instead of scrolling lists. This also matches "show less".

## Cuts and deferrals

- Quick Settings tile: build only if everything else is green.
- Export/import settings: only if time remains.
- Notification on alert: skipped on purpose (needs network and permission).
- Drag reorder: replaced by up/down arrows.
- Material 3 Expressive alpha components: replaced by hand-made expressive styling on stable Material 3.

## Risks and handling

| Risk | Handling |
| --- | --- |
| Build runs out of memory | 1 GB Gradle heap, no parallel, no daemon issues, staged builds, `--no-daemon` if needed |
| Glance API mismatch | Pin Glance 1.1.1, Compose BOM 2024.10.01, Kotlin 1.9.24, AGP 8.5.2, all known together |
| Cannot verify on a phone | No emulator here. Verify by compile, unit tests, lint-free build, APK inspection with aapt (manifest, permissions, widget providers, signing) and a rendered mock of each widget layout from the layout code is not possible; so the report says visual behavior is unverified |
| GitHub push blocked | Local git is the source of truth; push when a token for the new repo exists |

## Build plan (order)

1. Scaffold, Gradle wrapper, theme engine, icon. Debug APK builds. (Milestone A)
2. Models, sample JSON, repository, settings, outbox. Unit tests for outbox and night guard. (Milestone B)
3. App screens: Home, Questions with answer sheet, Notes, Outbox, Settings with live preview. (Milestone C)
4. Widgets: shared renderer, all-in-one, per-tab providers, size classes, confirm flow. (Milestone D)
5. Remaining tabs in the app, adaptive two-pane layout, shortcuts, haptics. (Milestone E)
6. Demo scenarios, states, polish, docs, README, final debug APK, Drive delivery. (Milestone F)

Definition of done: debug APK installs on a Fold8 and the widget list shows 9 widgets; app works end to end on demo data; project builds from a clean checkout with one command.

## Wireframe review finding (inner medium)

The first wireframe of inner medium (330dp) put a labelled active chip plus seven more chips in one row. Eight tabs do not fit that way, the last two clipped. Fix: at inner medium the chip bar is icons only (34dp each, 8 fit in 306dp) and the active tab name sits in the card header. Labelled chips are used only from inner large (400dp and up). Wireframes in `docs/wireframes` were regenerated.

## Addendum (Sky, 23:31): in-app update, more customization, stretch remote app

1. In-app update, same idea as the Guitar app: Settings > Behavior > App updates. Sky pastes the link to the APK on Google Drive. "Check for update" downloads it into the app's private files, reads its version code with the package manager, compares with the installed one, and says "up to date" or offers "Install version X". The system installer shows its normal confirm screen. This needs the INTERNET and REQUEST_INSTALL_PACKAGES permissions. INTERNET is used only by this user-started download; the data layer stays offline in this build. Google Drive share links are rewritten to direct-download form. No account, no token.
2. More customization and widget variations: added after v2. Widget style variants per widget (Card, Flat, Glass, Minimal), header on/off, row count cap, number format, 12/24h time, relative or absolute time, per-widget accent override, density per widget. See `07-customization-matrix.md`.
3. Stretch, only after the main app is solid: a separate "Remote panel" app/widget for smart devices. Architecture and demo mode are planned in `08-remote-panel-architecture.md`. No real accounts or credentials. Waiting for Sky's list of brands.
