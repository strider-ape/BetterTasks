# Better Tasks

A tiny Android app for the priority items you might forget, with a home-screen widget that
**hides itself when there's nothing to check**.

<p align="center">
  <img src="docs/screenshots/widget.png" alt="The Better Tasks widget on a home screen: Don't forget, 5, and five items with priority bars" width="480">
</p>

<table align="center">
  <tr>
    <td align="center"><img src="docs/screenshots/app.png" alt="The app's list of priority items" width="270"><br><sub>The app</sub></td>
    <td align="center"><img src="docs/screenshots/quick-add.png" alt="The quick add dialog over the home screen" width="360"><br><sub>Quick add from the widget's +</sub></td>
  </tr>
</table>

- Add items with a priority (High / Medium / Low); the list and widget sort by priority.
- The widget shows your items with a thin priority bar, a count, and a + button for quick add.
  Tap an item anywhere to check it off: its bar turns into a tick and it leaves a moment later.
- When everything is checked off, the widget draws nothing, so only your wallpaper shows.
  It comes back as soon as you add something in the app. Its space on the home screen stays
  reserved, and tapping it does nothing.
- Checked items move to the app's Done list. Untick one to bring it back, or swipe it away to delete
  it (with Undo).
- Long-press the app icon → **Add item** for a quick add dialog.

## Download

**[Get the latest APK from Releases](https://github.com/strider-ape/BetterTasks/releases/latest)**
(2.3 MB, Android 12 or later). Each release lists the APK's SHA-256 and the signing certificate,
so you can check the download. New versions install as updates over old ones.

## Build

```bash
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Needs JDK 17+ and the Android SDK (compileSdk 37). minSdk 31 (Android 12).
Release signing reads `keystore.properties` + `release.jks` from the project root if present
(both git-ignored); otherwise builds use the debug key.
