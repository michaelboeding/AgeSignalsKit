# AgeSignalsKit

Request an age range from Google Play in Kotlin. The core library checks whether mandatory sharing applies, requests access and reads the range only when Play reports `SHARED`.

[When to use it](docs/WHY.md) · [Customize the sheet](#customize-the-sheet) · [Example app](demo/src/main/kotlin/io/github/michaelboeding/ageassurance/demo/DemoActivity.kt) · [AgeRangeKit for Apple platforms](https://github.com/michaelboeding/AgeRangeKit) · [MIT](LICENSE)

## Install

The library keeps the same `io.github.michaelboeding` coordinates. Add the pinned Maven repository to your existing `settings.gradle.kts` repositories.

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://raw.githubusercontent.com/michaelboeding/AgeSignalsKit/b5e90704928a1107575e818bd281117bd683bc3c/") {
            content { includeGroup("io.github.michaelboeding") }
        }
    }
}
```

Add the core library to your app’s `build.gradle.kts`. The two UI modules are optional.

```kotlin
dependencies {
    implementation("io.github.michaelboeding:ageassurance:0.3.0")

    // Optional UI
    implementation("io.github.michaelboeding:ageassurance-compose:0.3.0")
    implementation("io.github.michaelboeding:ageassurance-views:0.3.0")
}
```

Requires AndroidX and API 24+ with Play Age Signals 0.0.6. The sample builds with JDK 17, Kotlin 2.2.20 and compile SDK 36. For a local install, extract the [Maven ZIP](https://github.com/michaelboeding/AgeSignalsKit/releases/tag/0.3.0) and replace the repository URL with the directory containing `io/`.

## Use a delegate

Call from a visible activity with an attached window. Pass `inScope = true` only when your app is required to request a signal. The disabled policy skips Google Play.

```kotlin
import androidx.activity.ComponentActivity
import io.github.michaelboeding.ageassurance.*
import kotlinx.coroutines.Job

class AccountActivity : ComponentActivity(), AgeAssuranceDelegate {
    private var request: Job? = null
    var result: AgeCheckResult? = null
        private set

    fun checkAge(inScope: Boolean) {
        request?.cancel()
        result = null
        val policy = if (inScope) AgeCheckPolicy.REQUIRED_FOR_ELIGIBLE_USERS
                     else AgeCheckPolicy.DISABLED
        request = AgeAssuranceKit.checkAge(this, policy, delegate = this)
    }

    override fun onAgeCheckResult(result: AgeCheckResult) {
        this.result = result
    }
}
```

The job runs in the activity’s lifecycle scope. The delegate receives at most one callback on the main thread. Cancellation, a stopped activity at delivery, or a closing activity suppresses the callback. Cancel the job and clear the previous result when accounts change.

For a coroutine in a regular `Activity`, call `val result = AgeAssuranceKit.checkAge(activity, policy)`. The suspending overload propagates cancellation. In Compose, launch from an event or effect to avoid repeated requests.

## Results

| Result | Meaning |
| --- | --- |
| `Disabled` | Your app skipped the check. |
| `NotApplicable` | Play did not report mandatory sharing. |
| `Shared(range)` | Read `lowerBound`, `upperBound` and the optional `band`. |
| `NotShared` | Play returned no permission to read a range. |
| `VerificationRequired` | The user needs to complete verification through Google Play. |
| `Unavailable(issue)` | The check could not finish. An overlapping request returns `IN_PROGRESS`. |

Only `Shared` provides age information. A range crossing 13, 16 or 18 keeps its original bounds and has a `null` band. The kit never stores results. Follow the [Play Age Signals terms](https://developer.android.com/google/play/age-signals/overview).

## Customize the sheet

The optional notices belong to your app. Google Play controls its own prompts. Omit `style` for the Material defaults. Turn on **Custom style** in the [demo](demo/src/main/kotlin/io/github/michaelboeding/ageassurance/demo/DemoActivity.kt) to compare the two appearances.

| | Default | Custom |
| --- | --- | --- |
| Compose | <img src="docs/compose.png" width="205" alt="Default Compose sheet"> | <img src="docs/compose-custom.png" width="205" alt="Centered Compose sheet with a mint button"> |
| Views | <img src="docs/views.png" width="205" alt="Default Views dialog"> | <img src="docs/views-custom.png" width="205" alt="Centered Views dialog with a mint button"> |

### Compose

```kotlin
import androidx.compose.ui.graphics.Color
import io.github.michaelboeding.ageassurance.compose.AgeNoticeSheet
import io.github.michaelboeding.ageassurance.compose.AgeNoticeSheetStyle

val style = AgeNoticeSheetStyle(
    tint = Color(0xFF72E6D4), background = Color(0xFF102D3B),
    titleColor = Color.White, messageColor = Color(0xFFD2E0E5),
    actionTextColor = Color.Black, centered = true
)
```

Pass `style` to `AgeNoticeSheet` along with the strings and callbacks. Supply an `icon` composable or omit it. Set `showsGrabber = false` to hide the handle. Remove the sheet from composition on dismiss and on action.

### Views

```kotlin
import android.graphics.Color
import io.github.michaelboeding.ageassurance.views.AgeNoticeDialogStyle
import io.github.michaelboeding.ageassurance.views.ageNoticeDialog

val style = AgeNoticeDialogStyle(
    tint = Color.rgb(114, 230, 212), background = Color.rgb(16, 45, 59),
    titleColor = Color.WHITE, messageColor = Color.LTGRAY,
    actionTextColor = Color.BLACK, centered = true
)
```

Pass `style` to `ageNoticeDialog` and call `show()`. Use resolved colors, a drawable resource for `icon`, and `tintIcon = false` for a full-color logo. Set `theme` to a Material bottom sheet theme for custom typography and corners. Dismiss the dialog when the host is destroyed.

Both APIs accept localized text and an optional second button. Supply both `actionTitle` and `onAction` to show it.

## Preview and test

Run the demo with the Compose plugin and a Material 3 theme. It uses sample data and skips live requests.

```sh
./gradlew testDebugUnitTest lintDebug :demo:assembleDebug
./gradlew :ageassurance:connectedDebugAndroidTest :demo:connectedDebugAndroidTest
./gradlew publish
```

Device tests use Google’s `FakeAgeSignalsManager`. The last command writes a local repository to `build/maven`. Test real signals in a Play-distributed build. Sideloads can return `APP_NOT_OWNED`.

[Gradle wrapper license](gradle/wrapper/LICENSE) · [Notice](gradle/wrapper/NOTICE)
