package io.github.michaelboeding.ageassurance

import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.android.play.agesignals.*
import com.google.android.play.agesignals.model.AgeSignalsStatus
import com.google.android.play.agesignals.model.ApplicableAgeFeature
import com.google.android.play.agesignals.testing.FakeAgeSignalsManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

class FakeHost : ComponentActivity()

/** Exercise the actual Google request builders and Tasks without contacting Play. */
@RunWith(AndroidJUnit4::class)
class PlaySourceTest {
    @Test fun oneMainThreadCallbackPerRequest() {
        ActivityScenario.launch(FakeHost::class.java).use { scenario ->
            val results = mutableListOf<AgeCheckResult>()
            lateinit var job: Job
            scenario.onActivity { host ->
                job = AgeAssuranceKit.checkAge(host, AgeCheckPolicy.DISABLED) {
                    assertEquals(Looper.getMainLooper(), Looper.myLooper())
                    results.add(it)
                }
            }
            runBlocking { job.join() }
            assertEquals(listOf(AgeCheckResult.Disabled), results)
        }
    }

    @Test fun cancelledRequestSkipsCallback() {
        ActivityScenario.launch(FakeHost::class.java).use { scenario ->
            val results = mutableListOf<AgeCheckResult>()
            lateinit var job: Job
            scenario.onActivity { host ->
                job = AgeAssuranceKit.checkAge(host, AgeCheckPolicy.DISABLED) { results.add(it) }
                job.cancel()
            }
            runBlocking { job.join() }
            assertEquals(0, results.size)
        }
    }

    @Test fun stoppedHostCannotPresentOrReceiveCallbacks() {
        ActivityScenario.launch(FakeHost::class.java).use { scenario ->
            val results = mutableListOf<AgeCheckResult>()
            lateinit var job: Job
            scenario.moveToState(Lifecycle.State.CREATED)
            scenario.onActivity { host ->
                assertEquals(false, PlaySource(host, FakeAgeSignalsManager()).canPresent())
                job = AgeAssuranceKit.checkAge(host, AgeCheckPolicy.DISABLED) { results.add(it) }
            }
            runBlocking { job.join() }
            assertEquals(0, results.size)
        }
    }

    private fun check(status: Int): AgeCheckResult {
        ActivityScenario.launch(FakeHost::class.java).use { scenario ->
            lateinit var host: FakeHost
            scenario.onActivity { host = it }
            InstrumentationRegistry.getInstrumentation().waitForIdleSync()
            return runBlocking(Dispatchers.Main) {
                val fake = FakeAgeSignalsManager()
                fake.setNextApplicableAgeFeaturesResult(
                    ApplicableAgeFeaturesResult.builder()
                        .setFeatures(setOf(ApplicableAgeFeature.MANDATORY_SHARING)).build()
                )
                fake.setNextAgeSignalsAccessResult(
                    AgeSignalsAccessResult.builder().setAgeSignalsStatus(status).build()
                )
                if (status == AgeSignalsStatus.SHARED) {
                    fake.setNextAgeSignalsResult(
                        AgeSignalsResult.builder().setAgeLower(13).setAgeUpper(15).build()
                    )
                }
                RequestCoordinator().check(AgeCheckPolicy.REQUIRED_FOR_ELIGIBLE_USERS, PlaySource(host, fake))
            }
        }
    }

    @Test fun sharedRange() {
        val result = check(AgeSignalsStatus.SHARED) as AgeCheckResult.Shared
        assertEquals(AgeBand.FROM_13_TO_15, result.range.band)
    }

    @Test fun verificationRequired() {
        assertEquals(AgeCheckResult.VerificationRequired, check(AgeSignalsStatus.VERIFICATION_REQUIRED))
    }

    @Test fun notShared() {
        assertEquals(AgeCheckResult.NotShared, check(AgeSignalsStatus.NOT_SHARED))
    }
}
