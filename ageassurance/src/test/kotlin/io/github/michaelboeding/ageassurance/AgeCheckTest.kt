package io.github.michaelboeding.ageassurance

import com.google.android.play.agesignals.model.AgeSignalsErrorCode
import com.google.android.play.agesignals.model.AgeSignalsStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class AgeCheckTest {
    private val runner = RequestCoordinator()
    private val enabled = AgeCheckPolicy.REQUIRED_FOR_ELIGIBLE_USERS

    private class Fake : SignalSource {
        var present = true
        var applicable = true
        var status: Int? = AgeSignalsStatus.SHARED
        var bounds: Pair<Int?, Int?> = 13 to 15
        var afterRead: () -> Unit = {}
        var beforeAccess: suspend () -> Unit = {}
        val calls = mutableListOf<String>()
        override fun canPresent() = present
        override suspend fun isApplicable(): Boolean {
            calls += "applicable"
            beforeAccess()
            return applicable
        }
        override suspend fun accessStatus(): Int? {
            calls += "access"
            return status
        }
        override suspend fun readBounds(): Pair<Int?, Int?> {
            calls += "bounds"
            afterRead()
            return bounds
        }
    }

    @Test fun standardBands() {
        assertEquals(AgeBand.UNDER_13, SharedAgeRange.fromBounds(0, 12)?.band)
        assertEquals(AgeBand.UNDER_13, SharedAgeRange.fromBounds(null, 12)?.band)
        assertEquals(AgeBand.FROM_13_TO_15, SharedAgeRange.fromBounds(13, 15)?.band)
        assertEquals(AgeBand.FROM_16_TO_17, SharedAgeRange.fromBounds(16, 17)?.band)
        assertEquals(AgeBand.ADULT, SharedAgeRange.fromBounds(18, null)?.band)
    }

    @Test fun unknownOrOverlappingBounds() {
        assertNull(SharedAgeRange.fromBounds(18, 17))
        assertNull(SharedAgeRange.fromBounds(null, null))
        assertNull(SharedAgeRange.fromBounds(-1, 5))
        assertNull(SharedAgeRange.fromBounds(null, -1))
        assertNull(SharedAgeRange.fromBounds(16, null)?.band)
        val custom = requireNotNull(SharedAgeRange.fromBounds(13, 17))
        assertNull(custom.band)
        assertEquals(13, custom.lowerBound)
        assertEquals(17, custom.upperBound)
    }

    @Test fun disabledMakesNoCalls() = runTest {
        val fake = Fake()
        assertEquals(AgeCheckResult.Disabled, runner.check(AgeCheckPolicy.DISABLED, fake))
        assertTrue(fake.calls.isEmpty())
    }

    @Test fun skipOutsideMandatorySharingRegions() = runTest {
        val fake = Fake().apply { applicable = false }
        assertEquals(AgeCheckResult.NotApplicable, runner.check(enabled, fake))
        assertEquals(listOf("applicable"), fake.calls)
    }

    @Test fun declinesAndVerificationNeverReadBounds() = runTest {
        for ((status, expected) in listOf(
            AgeSignalsStatus.NOT_SHARED to AgeCheckResult.NotShared,
            AgeSignalsStatus.VERIFICATION_REQUIRED to AgeCheckResult.VerificationRequired,
            null to AgeCheckResult.Unavailable(AgeCheckIssue.INVALID_RESPONSE),
            888 to AgeCheckResult.Unavailable(AgeCheckIssue.INVALID_RESPONSE)
        )) {
            val fake = Fake().also { it.status = status }
            assertEquals(expected, runner.check(enabled, fake))
            assertEquals(listOf("applicable", "access"), fake.calls)
        }
    }

    @Test fun requestOrderAndNoCachedResults() = runTest {
        val fake = Fake()
        assertEquals(AgeCheckResult.Shared(requireNotNull(SharedAgeRange.fromBounds(13, 15))),
            runner.check(enabled, fake))
        assertEquals(listOf("applicable", "access", "bounds"), fake.calls)
        fake.bounds = null to null
        assertEquals(AgeCheckResult.Unavailable(AgeCheckIssue.INVALID_RESPONSE), runner.check(enabled, fake))
    }

    @Test fun lostActivityPreventsPrompt() = runTest {
        val fake = Fake().apply { beforeAccess = { present = false } }
        assertEquals(AgeCheckResult.Unavailable(AgeCheckIssue.PRESENTER_UNAVAILABLE), runner.check(enabled, fake))
        assertEquals(listOf("applicable"), fake.calls)
    }

    @Test fun losingActivityWhileReadingDiscardsTheRange() = runTest {
        val fake = Fake().apply { afterRead = { present = false } }
        val result = runner.check(enabled, fake)
        assertEquals(AgeCheckResult.Unavailable(AgeCheckIssue.PRESENTER_UNAVAILABLE), result)
        assertEquals(listOf("applicable", "access", "bounds"), fake.calls)
    }

    @Test fun cancellationPropagatesAndReleasesLock() = runTest {
        val fake = Fake().apply { beforeAccess = { throw CancellationException() } }
        try {
            runner.check(enabled, fake)
            fail("Cancellation was swallowed")
        } catch (_: CancellationException) {
            assertEquals(listOf("applicable"), fake.calls)
        }
        assertTrue(runner.check(enabled, Fake()) is AgeCheckResult.Shared)
    }

    @Test fun overlappingCallsDoNotShareAResult() = runTest {
        val nested = Fake()
        val outer = Fake().apply {
            beforeAccess = {
                assertEquals(AgeCheckResult.Unavailable(AgeCheckIssue.IN_PROGRESS), runner.check(enabled, nested))
            }
        }
        assertTrue(runner.check(enabled, outer) is AgeCheckResult.Shared)
        assertTrue(nested.calls.isEmpty())
    }

    @Test fun errorsAreNotDeclines() = runTest {
        val fake = Fake().apply { beforeAccess = { error("test failure") } }
        assertEquals(AgeCheckResult.Unavailable(AgeCheckIssue.UNEXPECTED), runner.check(enabled, fake))
        assertEquals(AgeCheckIssue.TEMPORARY_FAILURE, classify(AgeSignalsErrorCode.NETWORK_ERROR))
        assertEquals(AgeCheckIssue.APP_NOT_OWNED, classify(AgeSignalsErrorCode.APP_NOT_OWNED))
        assertEquals(AgeCheckIssue.UPDATE_REQUIRED, classify(AgeSignalsErrorCode.PLAY_STORE_VERSION_OUTDATED))
        assertEquals(AgeCheckIssue.SERVICE_UNAVAILABLE, classify(AgeSignalsErrorCode.PLAY_STORE_NOT_FOUND))
        assertEquals(AgeCheckIssue.UNEXPECTED, classify(1234))
    }
}
