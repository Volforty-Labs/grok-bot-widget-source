# Design v1 (first pass, straight from the spec)

## Principles

1. Show less, more clearly. A widget shows one thing well. The app shows the rest.
2. Calm by default. Quiet notes, no badges that nag, alerts only when critical.
3. Tap targets are 48dp or larger. Chips and buttons beat swipe.
4. One look everywhere: widget, app, and preview all read the same settings.

## Information architecture

Widgets (9): All-in-one, Questions, Volty brief, Fund brief, Reminders, Usage, Notes, Alerts, Bot status.

App (bottom bar on cover width, navigation rail on inner width):
- Home (tab previews, same cards as the widgets)
- Questions (full list, answer sheet)
- Briefs (Volty, Fund)
- Notes (composer)
- Settings (Appearance, Widgets and tabs, Behavior)

## Widget size behavior (v1)

| Class | Size dp (approx) | Layout |
| --- | --- | --- |
| Cover compact | 250x110 | Count + the one top item + "Open" |
| Cover tall | 250x250 | Header, 3 rows, chip row of two icons |
| Inner medium | 320x250 | Chip bar + 4 rows |
| Inner large | 400x330 | Chip bar + list left, detail right |

## Screens (v1)

Questions widget: header "Waiting on you (3)", newest card first, option buttons as chips, "Answer in app" for free text.

Brief widget: title, date, 3 bullets, "Read more".

Reminders: timed list with check circles, "standing" group below.

Usage: two bars (plan, tokens), percent text.

Alerts: red-accent cards, count in header, empty state "All clear".

Bot status: dot + name + state.

Notes: a single big "Write a note" button that opens the app composer.

## Settings (v1)

Straight list: theme, accent, density, radius, transparency, tab toggles, refresh interval, wake default.

## Weak spots found by reading v1 against the spec and against real use

- Tapping an option in a cramped widget sends the answer instantly. One stray tap on a Fold cover screen means a wrong answer to a bot. Needs a confirm step.
- No way to see what was sent, or if something is still queued. The retry queue is invisible.
- Briefs as "3 bullets" waste the inner screen and starve the cover.
- Reminders are read-only. A reminder widget you cannot tick is a poster.
- Usage as two bars hides the thing that matters: when will the quota run out?
- Settings is a flat list. Nothing explains what a change does to a widget.
- No way to judge empty, offline and error states without a live backend.
- Quick notes widget is just a button; typing is always in the app, so it needs to be one tap and ready to type.
- Fold behavior is only "resize". Nothing uses the inner screen's width in the app.
