# Better Tasks

A tiny Android app for the priority items you might forget, with a home-screen widget that
**hides itself when there's nothing to check**.

- Add items with a priority (High / Medium / Low); the list and widget sort by priority.
- The widget shows a checklist with a + button. Tap a circle to check an item off.
- When everything is checked off, the widget draws nothing, so only your wallpaper shows.
  It comes back as soon as you add something in the app. Its space on the home screen stays
  reserved; tapping it just opens the app (the launcher does that for a widget with nothing to tap).
- Long-press the app icon → **Add item** for a quick add dialog.

## Build

```bash
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Needs JDK 17+ and the Android SDK (compileSdk 37). minSdk 31 (Android 12).
Release signing reads `keystore.properties` + `release.jks` from the project root if present
(both git-ignored); otherwise builds use the debug key.
