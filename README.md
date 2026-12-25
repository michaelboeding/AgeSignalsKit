# AgeAssuranceKit for Android

**Request an age range from Google Play with one Kotlin call.** Get an explicit result for a shared range, a decline, a pending verification or an unavailable service. Add a native sheet only where it helps.

[Why use this?](docs/WHY.md) · [Install](#install) · [Quick start](#quick-start) · [Compose and Views](#optional-sheets) · [Sample app](demo) · [Swift version](https://github.com/michaelboeding/AgeAssuranceKit-Swift)

| Version | Minimum | Google API | License |
| --- | --- | --- | --- |
| 0.1.0 | Android 7.0 · API 24 | Play Age Signals 0.0.6 (beta) | [MIT](LICENSE) |

The core library checks for mandatory sharing, requests access and reads bounds only after a shared response. It does not persist results, collect birthdays, retain install IDs or include analytics. The UI modules are optional.

> [!IMPORTANT]
> Start with `DISABLED`. Only enable requests after confirming the app and use case are covered. Play's regional flag cannot decide that for you. Follow the [Play Age Signals terms](https://developer.android.com/google/play/age-signals/overview). Never use a signal for advertising, profiling or analytics.

## Install

**1.** In `settings.gradle.kts`, add the versioned Maven repository inside your existing `dependencyResolutionManagement.repositories` block. This public URL pins the generated files to a commit on the [maven branch](https://github.com/michaelboeding/AgeAssuranceKit-Android/tree/maven). No credentials are needed.

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://raw.githubusercontent.com/michaelboeding/AgeAssuranceKit-Android/7aa9d0e861455cfcd505769928531e82c9956745/") {
            content { includeGroup("io.github.michaelboeding") }
        }
    }
}
```

**2.** In the app's `build.gradle.kts`, start with the core library. Include either UI module as needed.

```kotlin
dependencies {
    implementation("io.github.michaelboeding:ageassurance:0.1.0")

    // Optional. Use the Compose plugin and enable Compose for this module.
    implementation("io.github.michaelboeding:ageassurance-compose:0.1.0")
    // Optional. Use a Material 3 host theme for the XML sheet.
    implementation("io.github.michaelboeding:ageassurance-views:0.1.0")
}
```

Use AndroidX, Kotlin 2.2.20, compile SDK 36 and JDK 17 for the reference build. The published Google 0.0.6 AAR declares minSdk 24. Do not override its manifest minimum. The [release](https://github.com/michaelboeding/AgeAssuranceKit-Android/releases/tag/0.1.0) also includes a Maven ZIP. To use the ZIP, extract it and replace the URL with the local directory containing `io/`. Gradle resolves upstream dependencies from Google and Maven Central.

## Quick start

Use a visible, attached Activity and a lifecycle-bound coroutine. A Compose screen can pass the host Activity to the same function. Do not call on every recomposition.

```kotlin
import android.app.Activity
import io.github.michaelboeding.ageassurance.*

suspend fun check(activity: Activity, inScope: Boolean): AgeCheckResult {
    val policy = if (inScope) AgeCheckPolicy.REQUIRED_FOR_ELIGIBLE_USERS
                 else AgeCheckPolicy.DISABLED
    return AgeAssuranceKit.checkAge(activity, policy)
}
```

[DemoActivity](demo/src/main/kotlin/io/github/michaelboeding/ageassurance/demo/DemoActivity.kt) shows a complete call, lifecycle handling and UI previews. The app determines whether and when to run a check. The library switches to the main dispatcher, propagates coroutine cancellation and declines overlapping checks.

## Handle each result

| Result | Meaning |
| --- | --- |
| `Disabled` | No platform call occurred. |
| `NotApplicable` | Play did not report mandatory sharing. The library skips the optional sharing flow. |
| `Shared` | Read `result.range.lowerBound`, `upperBound` and optional `band`. |
| `NotShared` | No range was shared. Respect this outcome. |
| `VerificationRequired` | Ask the user to finish in the Play Store. Do not collect an ID yourself. |
| `Unavailable` | Inspect `issue` for service, unsupported device, outdated components, ownership, presentation, busy, invalid response or transient errors. |

Bands are `UNDER_13`, `FROM_13_TO_15`, `FROM_16_TO_17` and `ADULT`. The bounds are inclusive. A custom range spanning bands preserves both bounds and has a null band. Missing or conflicting data never produces an adult result.

For `VerificationRequired`, offer a user-initiated route to Google Play. If the store is unavailable, provide instructions instead. Never loop on a declined request. [Google's request flow](https://developer.android.com/google/play/age-signals/request-age-signals) explains the difference.

## Optional sheets

<p align="center">
  <img src="docs/compose.png" alt="Jetpack Compose example with an optional retry sheet" width="258">
  <img src="docs/views.png" alt="Material Views example with the same message" width="258">
</p>

These are screenshots from the demo. Play controls its own verification UI. The two app-owned sheets accept localized text, icons and callbacks. They inherit the app's Material theme and can be used independently.

**Compose** — remove the sheet from composition when either callback fires.

```kotlin
import io.github.michaelboeding.ageassurance.compose.AgeNoticeSheet

// Inside a composable with showNotice and retry supplied by the app
if (showNotice) {
    AgeNoticeSheet(
        title = "Check unavailable",
        message = "You can try again or continue with other features.",
        dismissTitle = "Not now",
        onDismiss = { showNotice = false },
        actionTitle = "Try again",
        onAction = { showNotice = false; retry() }
    )
}
```

**Android Views** — call from a foreground Activity. Dismiss the dialog in `onDestroy` if it is still open.

```kotlin
import io.github.michaelboeding.ageassurance.views.ageNoticeDialog

val dialog = ageNoticeDialog(
    activity = this,
    title = "Check unavailable",
    message = "You can try again or continue with other features.",
    dismissTitle = "Not now",
    actionTitle = "Try again",
    onAction = ::retry
)
dialog.show()
```

## Build and test

Open the repo in Android Studio and run **demo**. Live requests are off. The sample previews UI using synthetic scenarios, even on devices without Google Play.

```sh
./gradlew testDebugUnitTest lintDebug :demo:assembleDebug
./gradlew :ageassurance:connectedDebugAndroidTest
./gradlew publish
```

The second command needs a connected emulator or device. The instrumentation suite uses Google's `FakeAgeSignalsManager`. The last command writes a local Maven repository to `build/maven`. Test an authorized Play-distributed build with real regional settings before shipping. Sideloads can return `APP_NOT_OWNED`.

[Regional availability](https://developer.android.com/distribute/age-appropriate-experiences/regional-protections) · [Design and legal context](docs/WHY.md) · [Report a bug](https://github.com/michaelboeding/AgeAssuranceKit-Android/issues)

Please use synthetic data in issues. The Gradle wrapper is separately covered by its [license](gradle/wrapper/LICENSE) and [notice](gradle/wrapper/NOTICE).
