package io.github.michaelboeding.ageassurance

import android.app.Activity
import android.view.View
import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.google.android.play.agesignals.AgeSignalsManager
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/** A single request delivers its result on the main thread. */
fun interface AgeAssuranceDelegate {
    fun onAgeCheckResult(result: AgeCheckResult)
}

object AgeAssuranceKit {
    private val coordinator = RequestCoordinator()

    /** Call from a visible screen. Cancelling the job or destroying the activity stops delivery. */
    fun checkAge(
        activity: ComponentActivity,
        policy: AgeCheckPolicy,
        delegate: AgeAssuranceDelegate
    ): Job = activity.lifecycleScope.launch(Dispatchers.Main) {
        val result = checkAge(activity, policy)
        ensureActive()
        if (!activity.isFinishing && !activity.isDestroyed &&
            activity.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        ) {
            delegate.onAgeCheckResult(result)
        }
    }

    /** Coroutine entry point for any foreground Activity. */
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
    injected: AgeSignalsManager? = null
) : SignalSource {
    private val manager by lazy {
        injected ?: AgeSignalsManagerFactory.create(activity.applicationContext)
    }

    override fun canPresent(): Boolean {
        if (activity.isFinishing || activity.isDestroyed) return false
        if (activity is LifecycleOwner && !activity.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            return false
        }
        val decor = activity.window?.decorView ?: return false
        return decor.isAttachedToWindow && decor.windowVisibility == View.VISIBLE
    }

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
    private val missingPresenter = AgeCheckResult.Unavailable(AgeCheckIssue.PRESENTER_UNAVAILABLE)

    suspend fun check(policy: AgeCheckPolicy, source: SignalSource): AgeCheckResult {
        val context = currentCoroutineContext()
        context.ensureActive()
        if (policy == AgeCheckPolicy.DISABLED) return AgeCheckResult.Disabled
        if (!lock.tryLock()) return AgeCheckResult.Unavailable(AgeCheckIssue.IN_PROGRESS)
        try {
            if (!source.canPresent()) return missingPresenter
            val applicable = source.isApplicable()
            context.ensureActive()
            if (!applicable) return AgeCheckResult.NotApplicable
            if (!source.canPresent()) return missingPresenter

            val status = source.accessStatus()
            context.ensureActive()
            if (!source.canPresent()) return missingPresenter
            return when (status) {
                AgeSignalsStatus.NOT_SHARED -> AgeCheckResult.NotShared
                AgeSignalsStatus.VERIFICATION_REQUIRED -> AgeCheckResult.VerificationRequired
                AgeSignalsStatus.SHARED -> {
                    val (lower, upper) = source.readBounds()
                    context.ensureActive()
                    if (!source.canPresent()) return missingPresenter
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
