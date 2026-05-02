# AGENTS.md — mytv (Android TV App)

## Project
- Android TV application (Kotlin + Jetpack Compose for TV / Leanback)
- Build system: Gradle (Kotlin DSL)

## Developer Commands
- Build: `./gradlew assembleDebug` / `./gradlew assembleRelease`
- Run tests: `./gradlew test`
- Single test: `./gradlew test --tests "com.example.mytv.MyTestClass"`
- Lint: `./gradlew lint`
- Clean + rebuild: `./gradlew clean assembleDebug`

## Architecture Notes
- `app/src/main/` — main application source
- `app/src/main/java/` — Kotlin source code
- `app/src/main/res/` — resources (layouts, strings, drawables)
- `app/src/main/AndroidManifest.xml` — app entrypoint and permissions
- TV-specific: use `android:banner` in manifest, `CATEGORY_LEANBACK_LAUNCHER` intent filter

## Conventions
- Follow Android/Kotlin official style (ktlint or detekt if configured)
- Compose for TV preferred over XML for new UI
- Target Android TV API level per `build.gradle.kts` `minSdk` / `targetSdk`

## Setup
- Requires Android SDK with TV system image for emulator testing
- `local.properties` or `ANDROID_HOME` env var must point to SDK
- Use Android Studio for emulator/device deployment (`adb install`)

## Gotchas
- TV apps must declare `android.software.leanback` as not required in manifest
- No touchscreen assumptions — all navigation via D-pad / remote
- Emulator without TV skin will not accurately represent focus behavior
