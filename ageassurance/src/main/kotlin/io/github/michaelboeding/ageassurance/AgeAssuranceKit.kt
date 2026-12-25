package io.github.michaelboeding.ageassurance

import android.app.Activity
import com.google.android.play.agesignals.AgeSignalsAccessRequest
import com.google.android.play.agesignals.AgeSignalsException
import com.google.android.play.agesignals.AgeSignalsManagerFactory
import com.google.android.play.agesignals.AgeSignalsRequest
import com.google.android.play.agesignals.ApplicableAgeFeaturesRequest
import com.google.android.play.agesignals.model.AgeSignalsErrorCode
import com.google.android.play.agesignals.model.AgeSignalsStatus
import com.google.android.play.agesignals.model.ApplicableAgeFeature
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/** Stateless across checks. No Activity, ID, age, or account is retained between calls. */
object AgeAssuranceKit {
    private val coordinator = RequestCoordinator()

    /**
     * Call from a visible Activity in a lifecycle-bound coroutine. Cancellation propagates.
     * The host determines scope before enabling checks. The SDK determines regional applicability.
     */
    suspend fun checkAge(activity: Activity, policy: AgeCheckPolicy): AgeCheckResult {
        currentCoroutineContext().ensureActive()
        if (policy == AgeCheckPolicy.DISABLED) return AgeCheckResult.Disabled
        return withContext(Dispatchers.Main.immediate) {
            coordinator.check(policy, PlaySource(activity))
        }
    }
}

internal interface SignalSource {
    fun canPresent(): Boolean
    suspend fun isApplicable(): Boolean
    suspend fun accessStatus(): Int?
    suspend fun readBounds(): Pair<Int?, Int?>
}

internal class PlaySource(
    private val activity: Activity,
    injected: com.google.android.play.agesignals.AgeSignalsManager? = null
) : SignalSource {
    private val manager by lazy {
        injected ?: AgeSignalsManagerFactory.create(activity.applicationContext)
    }

    override fun canPresent() = !activity.isFinishing && !activity.isDestroyed &&
        activity.window?.decorView?.isAttachedToWindow == true

    override suspend fun isApplicable(): Boolean {
        val request = ApplicableAgeFeaturesRequest.builder().build()
        val result = manager.getApplicableAgeFeatures(request).await()
        return ApplicableAgeFeature.MANDATORY_SHARING in result.features()
    }

    override suspend fun accessStatus(): Int? {
        val request = AgeSignalsAccessRequest.builder().setActivity(activity).build()
        return manager.requestAgeSignalsAccess(request).await().ageSignalsStatus()
    }

    override suspend fun readBounds(): Pair<Int?, Int?> {
        val response = manager.checkAgeSignals(AgeSignalsRequest.builder().build()).await()
        return response.ageLower() to response.ageUpper()
    }
}

internal class RequestCoordinator {
    private val lock = Mutex()

    suspend fun check(policy: AgeCheckPolicy, source: SignalSource): AgeCheckResult {
        val context = currentCoroutineContext()
        context.ensureActive()
        if (policy == AgeCheckPolicy.DISABLED) return AgeCheckResult.Disabled
        if (!lock.tryLock()) return AgeCheckResult.Unavailable(AgeCheckIssue.IN_PROGRESS)
        try {
            if (!source.canPresent()) return AgeCheckResult.Unavailable(AgeCheckIssue.PRESENTER_UNAVAILABLE)
            val applicable = source.isApplicable()
            context.ensureActive()
            if (!applicable) return AgeCheckResult.NotApplicable
            if (!source.canPresent()) return AgeCheckResult.Unavailable(AgeCheckIssue.PRESENTER_UNAVAILABLE)

            val status = source.accessStatus()
            context.ensureActive()
            return when (status) {
                AgeSignalsStatus.NOT_SHARED -> AgeCheckResult.NotShared
                AgeSignalsStatus.VERIFICATION_REQUIRED -> AgeCheckResult.VerificationRequired
                AgeSignalsStatus.SHARED -> {
                    if (!source.canPresent()) return AgeCheckResult.Unavailable(AgeCheckIssue.PRESENTER_UNAVAILABLE)
                    val (lower, upper) = source.readBounds()
                    context.ensureActive()
                    val range = SharedAgeRange.fromBounds(lower, upper)
                        ?: return AgeCheckResult.Unavailable(AgeCheckIssue.INVALID_RESPONSE)
                    AgeCheckResult.Shared(range)
                }
                else -> AgeCheckResult.Unavailable(AgeCheckIssue.INVALID_RESPONSE)
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            context.ensureActive()
            return AgeCheckResult.Unavailable(
                if (error is AgeSignalsException) classify(error.errorCode) else AgeCheckIssue.UNEXPECTED
            )
        } finally {
            lock.unlock()
        }
    }
}

internal fun classify(code: Int): AgeCheckIssue = when (code) {
    AgeSignalsErrorCode.DEVICE_NOT_SUPPORTED -> AgeCheckIssue.UNSUPPORTED_SYSTEM
    AgeSignalsErrorCode.PLAY_STORE_VERSION_OUTDATED,
    AgeSignalsErrorCode.PLAY_SERVICES_VERSION_OUTDATED,
    AgeSignalsErrorCode.SDK_VERSION_OUTDATED -> AgeCheckIssue.UPDATE_REQUIRED
    AgeSignalsErrorCode.NETWORK_ERROR,
    AgeSignalsErrorCode.CANNOT_BIND_TO_SERVICE,
    AgeSignalsErrorCode.CLIENT_TRANSIENT_ERROR -> AgeCheckIssue.TEMPORARY_FAILURE
    AgeSignalsErrorCode.APP_NOT_OWNED -> AgeCheckIssue.APP_NOT_OWNED
    AgeSignalsErrorCode.API_NOT_AVAILABLE,
    AgeSignalsErrorCode.PLAY_STORE_NOT_FOUND,
    AgeSignalsErrorCode.PLAY_SERVICES_NOT_FOUND -> AgeCheckIssue.SERVICE_UNAVAILABLE
    else -> AgeCheckIssue.UNEXPECTED
}
