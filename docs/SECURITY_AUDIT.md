# Grok Bot Widget: safety audit note (v0.2.2)

Written for anyone reviewing the source. All of this is checkable in the code.

## What the app does
Shows demo data about "bots" in 9 home-screen widgets and an app. Everything shown is sample data bundled in the app. There is no login, no account, no backend.

## Permissions (final manifest)
- None of its own. v0.2.2 requests no `INTERNET` and no `REQUEST_INSTALL_PACKAGES`. The manifest explicitly removes both, plus boot-start, wake-lock and foreground-service (WorkManager would otherwise merge them in). Only `ACCESS_NETWORK_STATE` and an internal non-exported receiver permission from AndroidX remain.
- Not requested: accessibility, overlay, SMS, contacts, location, microphone, camera, notifications, storage, device admin.

## Network calls
None. The app cannot open a connection. "App updates" shows the installed version and opens the update link in the browser (an `ACTION_VIEW` intent); the browser downloads the file and Android's own installer handles it. No FileProvider, no installer code.

## Data handling
- Settings, outbox drafts and demo state live in app-private `SharedPreferences`. `allowBackup=false`.
- Sent "answers" and "notes" go to a local outbox that simulates delivery. Nothing leaves the phone.

## Code loading and process execution
None: no `DexClassLoader`, `Runtime.exec`, `ProcessBuilder`, `loadLibrary`, `Class.forName` or reflection-based loading in the source (checked with grep).

## Components
- 1 activity (launcher), exported.
- 9 widget receivers (exported, as Android requires for app widgets, each handling only `APPWIDGET_UPDATE`).
- 1 Quick Settings tile service (protected by the system `BIND_QUICK_SETTINGS_TILE` permission).

## Build
Kotlin, Jetpack Compose, Glance 1.1.1, WorkManager 2.9.1. minSdk 31, targetSdk 34. R8 shrinking on, not debuggable, signed with a personal release key kept outside the repo.

## Why Play Protect may flag a sideloaded app like this (not known)
Play Protect does not tell us its reason. v0.2.0 had a debug signing key, was debuggable, and had boot/wake/foreground permissions. v0.2.1 fixed those. v0.2.2 also drops internet access and the install permission, so the manifest is now as clean as an Android app can be. If it is still flagged, the likely reason is reputation: a brand-new app from an unknown signer that Google has never seen is sometimes flagged regardless of its contents. The guitar app installing fine does not contradict this (different signer and history). Remaining options if needed: an unshrunk build, or a different package name. Neither is certain to help.
