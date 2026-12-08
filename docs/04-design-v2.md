# Design v2 (second pass: v1 fixed, features folded in)

## Art direction

Name: Grok Bot Widget. Mood: a quiet control room. Calm surfaces, one confident accent, big readable numbers, soft depth. Think "instrument panel", not "inbox".

Shape language: large continuous corners (default 28dp on widgets, 24dp cards inside), pill chips, circular status dots. Radius slider from 8dp to 36dp.

Color: tonal surfaces from the accent (Material 3 tonal palette generated in code from a hue), neutral ink on paper. Dynamic color is one of three theme modes. Signature accent "Signal" (violet-blue) plus Ember, Mint, Sky, Rose, Amber, and a custom hue slider.

Type: sans default. Large numerals for counts and usage. Labels in small caps style with letter spacing. Optional rounded, serif, mono.

Motion (app only; Glance cannot animate): shared-axis transitions between tabs, spring on chips, number count-up on Usage, check-draw on reminder tick.

Details: status dots with distinct shapes as well as colors (round = working, square = waiting, triangle = stuck) so color is never the only signal.

## Widget model

State per widget instance: active tab, expanded question id, pending answer (question, option, wake). Held in SharedPreferences keyed by widget id.

### Cover compact (4x2, about 250x110dp)

One line header (tab icon, tab name, count). One hero line: the top item, two lines max. Single action: open app at that item. No chips. If the tab is the all-in-one, a small `< >` pair at the right edge cycles tabs.

### Cover tall (4x3 / 4x4, about 250x250dp)

Header with count and prev/next. Up to 3 rows with generous padding. Bottom action row: two large buttons maximum. All-in-one shows the tab chips as an icon-only row (8 icons, 40dp each, scrolls not needed since hidden tabs drop out).

### Inner medium (5x4, about 330x250dp)

Chip bar with labels for the active tab and icons for the rest. Four rows. Questions show options as chips under the question.

### Inner large (6x4 / 5x5, about 440x330dp)

Two columns. Left: chip bar and list. Right: the selected item in detail, with answer controls. Briefs show headline plus highlights plus numbers. Usage shows gauge plus sparkline.

## Per-tab content (v2)

Questions: newest first. Card: from, relative time, text (3 lines cover, full inner), option chips, "Write answer" opens the app sheet. Tap an option: card switches to confirm state (`Send "Yes"`, `Send and wake`, `Cancel`). Quiet send is the primary button unless wake default says otherwise. Sent card disappears, outbox gains an entry.

Volty brief and Fund brief: headline, 3 highlight bullets cover-size, numbers strip on inner (Fund: portfolio change, cash, top mover; Volty: tasks due, meetings, spend). Unread dot until opened. "Mark read" in the app.

Reminders: tick circle per row (works from the widget), timed rows first then standing. Snooze 1h from the app and the inner widget. Header shows "3 of 7 done".

Usage: plan gauge (ring) and token gauge, "resets in 9 days", projection ("at this pace tokens run out in about 4 days"), 7-day sparkline in the app and inner large widget (drawn from bar glyphs in the widget).

Alerts: only critical. Each card has a clear title, a one-line reason, "Got it" to acknowledge. Count is red on the chip. Empty state: "All clear. Nothing critical."

Bot status: row per bot with shape+color dot, state, last active. A bot waiting on Sky has a "Open question" button.

Notes: composer button on cover; on inner sizes show the three template chips ("Pause Fund bot", "Remind me tomorrow", "Check in at 9"). Tapping a chip opens the app composer prefilled, ready to send.

## App (v2)

Navigation: bottom bar under 600dp, rail at 600dp and up. Inner screen (about 840dp wide): two panes (list left, detail right) on Questions, Briefs, Outbox.

Screens: Home (live tab previews in the same card components), Questions, Briefs, Reminders, Usage, Alerts, Bots, Notes, Outbox, Settings.

Settings:

- Appearance: preset row, theme (system/light/dark/dynamic), accent swatches and hue slider, font, density, corner radius, widget transparency. A sticky live preview card sits at the top and updates while sliders move.
- Widgets and tabs: tab switches, per-widget card order and visibility (up/down arrows), template chips editor.
- Behavior: wake default (quiet/wake), night guard (on/off, start and end time), refresh interval, haptics, stale hint toggle, demo scenario (Normal, Busy, Empty, Offline, Error), "New question arrives" button, reset demo data.
- Connection: shows "Demo data (default)". Live is listed as not set up, with a plain list of what it needs. No fields to type a host in yet.

## Data layer (v2)

```
DataSource (interface): questions(), briefs(), reminders(), usage(), alerts(), bots(), submitAnswer(id, answer, wake), submitNote(text, wake)
  DemoDataSource  -> bundled JSON assets + local state (default)
  LiveDataSource  -> contract only, same JSON shapes, not compiled in this build
Repository: cache (SharedPreferences JSON), outbox with backoff and idempotency key, settings store, stale clock
Widgets and app both read Repository snapshots. Widgets never touch a DataSource.
```
