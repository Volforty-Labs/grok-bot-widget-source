# Grok Bot Widget

Android app (Galaxy Z Fold, minSdk 31) with a home-screen widget family for Grok bot status, questions, briefs, reminders, usage, notes and alerts. Demo data is the default. Nothing connects to a real account.

- Build: `./gradlew :app:assembleDebug` (JDK 17, Android SDK 34). Debug APK is signed with the standard Android debug key from the build machine (no keystore is committed), so updates only install over each other when built on the same machine.
- Docs: `docs/` (brief, two design iterations, features, branding, customization matrix, remote panel plan, wireframes).
- Widgets: all-in-one plus one per tab; four size classes; per-widget style and sections.
- In-app update: Settings > Update. Paste or keep the default Drive link; download, then install.
- Live connection (off by default) would need: a read-only endpoint, a scoped key kept in encrypted storage, and explicit owner approval.
- Unverified: nothing here has run on a device yet.
