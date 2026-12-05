# DriveFree

DriveFree is an independent Android driving companion. Version 0.3.0 adds local trip history.

## Implemented in 0.3.0
- Kotlin and Jetpack Compose Android app
- Runtime coarse/fine location permission request
- Live speed from Android location updates
- Trip distance, elapsed time, average speed and maximum speed while the app is open
- Start/stop trip controls
- Local trip storage using Room
- Trip history list with date, distance, duration, average and maximum speed

## Next milestones
- Foreground-service trip recording with clear notification and consent
- Map display and route replay
- Navigation with voice guidance
- Android Auto using supported Android for Cars APIs
- Vehicle profiles, favorites and optional social features

## Build
Open in Android Studio with Android SDK 35 support, sync Gradle, then run the app on an Android device. Grant location permission and enable Location/GPS before starting a trip. Stopped trips are saved in the app's local Room database on the phone.

## Important limitations
This version has not yet been built or tested on a physical device. GPS tracking currently runs only while the app is open; it stops receiving updates when the screen/app is no longer active. The app does not yet save route coordinates or provide navigation or Android Auto support.

DriveFree is independent and does not use Wheelz/Wheels proprietary code or branding. External traffic, speed-limit and hazard data may have provider limits, licence conditions or costs. Location data is sensitive; future background recording must be transparent and consent-based.
