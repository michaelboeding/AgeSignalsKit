# AgeAssuranceKit for Android

Request an age range from Google Play in Kotlin. The core library checks whether mandatory sharing applies, requests access and reads the range only when Play reports `SHARED`.

[When to use it](docs/WHY.md) · [Example app](demo/src/main/kotlin/io/github/michaelboeding/ageassurance/demo/DemoActivity.kt) · [Swift version](https://github.com/michaelboeding/AgeAssuranceKit-Swift) · [MIT](LICENSE)

## Install

Add the pinned Maven repository to your existing `settings.gradle.kts` repositories.

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://raw.githubusercontent.com/michaelboeding/AgeAssuranceKit-Android/a427ebb10e4d6efcfe510eeb9ae4bc6aa59c5496/") {
            content { includeGroup("io.github.michaelboeding") }
        }
    }
}
```

Add the core library to your app’s `build.gradle.kts`. The two UI modules are optional.

```kotlin
dependencies {
    implementation("io.github.michaelboeding:ageassurance:0.2.0")

    // Optional UI
    implementation("io.github.michaelboeding:ageassurance-compose:0.2.0")
    implementation("io.github.michaelboeding:ageassurance-views:0.2.0")
}
```

Requires AndroidX and API 24+ with Play Age Signals 0.0.6. The sample builds with JDK 17, Kotlin 2.2.20 and compile SDK 36. For a local install, extract the [Maven ZIP](https://github.com/michaelboeding/AgeAssuranceKit-Android/releases/tag/0.2.0) and replace the repository URL with the directory containing `io/`.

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

## Preview and test

<img src="docs/compose.png" width="240" alt="Retry sheet in Jetpack Compose"> <img src="docs/views.png" width="240" alt="Retry dialog in Android Views">

Google Play controls the system prompt. The [demo](demo/src/main/kotlin/io/github/michaelboeding/ageassurance/demo/DemoActivity.kt) uses sample data for these optional messages. Use `AgeNoticeSheet` with the Compose plugin or `ageNoticeDialog` with a Material 3 theme. Supply localized text and dismiss the dialog when the host is destroyed.

```sh
./gradlew testDebugUnitTest lintDebug :demo:assembleDebug
./gradlew :ageassurance:connectedDebugAndroidTest
./gradlew publish
```

Device tests use Google’s `FakeAgeSignalsManager`. The last command writes a local repository to `build/maven`. Test real signals in a Play-distributed build. Sideloads can return `APP_NOT_OWNED`.

[Gradle wrapper license](gradle/wrapper/LICENSE) · [Notice](gradle/wrapper/NOTICE)
