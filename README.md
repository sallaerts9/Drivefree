# DriveFree

DriveFree is an independent Android driving companion. The goal is to make trip recording, driving statistics, navigation and Android Auto support available without charging for DriveFree's own features.

## Current milestone
This repository contains the initial Android application scaffold. It is not yet a complete navigation app or a published APK.

## Planned roadmap
- Live speed, trip distance and duration
- Automatic and manual trip recording
- Average and maximum speed, trip history and route replay
- Multiple vehicle profiles and saved destinations
- Navigation with voice guidance
- Android Auto using supported Android for Cars APIs
- Optional social features with strong privacy defaults
- Dutch-first interface and additional languages later

## Technology
- Kotlin, Jetpack Compose and Material 3
- Android location APIs
- Room for local trip storage (planned)
- OpenStreetMap-compatible mapping (planned; attribution and licence terms will be respected)

## Privacy and service limits
Precise location and trip history are sensitive. Recording must be transparent and consent-based; local storage should be the default, and live location must never be shared without explicit opt-in.

DriveFree is independent and does not use Wheelz/Wheels proprietary code or branding. External traffic, speed-limit and hazard data may have provider limits, licence conditions or costs. Android Auto features must comply with Google's supported categories and quality requirements.

## Build
Open this project in Android Studio with Android SDK 35 support, allow Gradle sync, then run the app configuration on an Android device or emulator.

An APK has not yet been built or tested. Android Auto and turn-by-turn navigation are roadmap items, not implemented in this initial scaffold.
