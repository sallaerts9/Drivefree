# DriveFree

DriveFree is an independent Android driving companion. This repository contains an early Android application scaffold with an on-screen GPS trip tracker.

## Implemented in 0.2.0
- Kotlin and Jetpack Compose Android app
- Runtime coarse/fine location permission request
- Live speed from Android location updates
- Trip distance, elapsed time, average speed and maximum speed while the app is open
- Start/stop trip controls

## Next milestones
- Persist trips locally with Room and show trip history
- Reliable foreground-service trip recording with clear notification and consent
- Map display and route replay
- Navigation with voice guidance
- Android Auto using supported Android for Cars APIs
- Vehicle profiles, favorites and optional social features

## Build
Open in Android Studio with Android SDK 35 support, sync Gradle, then run the app on an Android device. Grant location permission and enable Location/GPS before starting a trip.

## Important limitations
This version has not yet been built or tested on a physical device. GPS tracking currently runs only while the app is open; it stops receiving updates when the screen/app is no longer active. It does not yet save trip history, provide turn-by-turn navigation or support Android Auto.

DriveFree is independent and does not use Wheelz/Wheels proprietary code or branding. External traffic, speed-limit and hazard data may have provider limits, licence conditions or costs. Location data is sensitive; future persistence and background recording must be transparent and consent-based.
