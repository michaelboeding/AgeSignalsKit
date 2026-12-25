package io.github.michaelboeding.ageassurance

/** The host app must confirm scope first. Disabled bypasses every Play call. */
enum class AgeCheckPolicy { DISABLED, REQUIRED_FOR_ELIGIBLE_USERS }

enum class AgeBand { UNDER_13, FROM_13_TO_15, FROM_16_TO_17, ADULT }

/** Inclusive bounds supplied by Play. A missing upper bound means an open-ended range. */
class SharedAgeRange private constructor(val lowerBound: Int?, val upperBound: Int?) {
    /** Null when the response spans standard bands, e.g. a custom 13–17 range. */
    val band: AgeBand?
        get() {
            val low = lowerBound ?: 0
            val high = upperBound ?: Int.MAX_VALUE
            return when {
                low >= 18 -> AgeBand.ADULT
                high < 13 -> AgeBand.UNDER_13
                low >= 13 && high < 16 -> AgeBand.FROM_13_TO_15
                low >= 16 && high < 18 -> AgeBand.FROM_16_TO_17
                else -> null
            }
        }

    override fun equals(other: Any?) =
        other is SharedAgeRange && lowerBound == other.lowerBound && upperBound == other.upperBound

    override fun hashCode() = 31 * lowerBound.hashCode() + upperBound.hashCode()

    companion object {
        /** For tests and custom app previews. Reject missing or contradictory bounds. */
        fun fromBounds(lower: Int?, upper: Int?): SharedAgeRange? {
            if (lower == null && upper == null) return null
            if ((lower ?: 0) < 0 || (upper ?: Int.MAX_VALUE) < (lower ?: 0)) return null
            return SharedAgeRange(lower, upper)
        }
    }
}

enum class AgeCheckIssue {
    UNSUPPORTED_SYSTEM, PRESENTER_UNAVAILABLE, SERVICE_UNAVAILABLE, UPDATE_REQUIRED,
    APP_NOT_OWNED, TEMPORARY_FAILURE, INVALID_RESPONSE, IN_PROGRESS, UNEXPECTED
}

/** Only Shared carries age information. None of the other outcomes implies adulthood. */
sealed interface AgeCheckResult {
    data object Disabled : AgeCheckResult
    data object NotApplicable : AgeCheckResult
    data object NotShared : AgeCheckResult
    data object VerificationRequired : AgeCheckResult
    data class Shared(val range: SharedAgeRange) : AgeCheckResult
    data class Unavailable(val issue: AgeCheckIssue) : AgeCheckResult
}
