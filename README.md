# DriveFree

Independent Android driving companion.

## Version 0.4.0
- Room-backed local trip history
- Foreground location service with persistent Android notification while a user-started trip is recording
- Location sampling continues when the app is backgrounded, subject to Android location permissions and OS restrictions
- Trip totals are saved locally when the user stops the trip

## Build and test
Open in Android Studio with Android SDK 35 support, sync Gradle and run on a physical Android device. Grant location permission and notification permission when prompted. Start a trip while the app is visible; the ongoing notification indicates active recording. Stop the trip from DriveFree to save its summary.

## Limitations
This version has not yet been built or tested on a physical device. Background location behavior depends on Android version, device battery policy and user permissions. This version does not yet save route coordinates, display maps, provide turn-by-turn voice navigation or support Android Auto.

DriveFree is independent and does not use Wheelz/Wheels proprietary code or branding. External map, traffic, speed-limit and hazard services may have licence limits or costs. Location data is sensitive; recording is explicit and trip summaries stay in the local database.
