package com.example.app_donation_blood.utils

/**
 * 30-Day Privacy Rule Engine:
 * After a request becomes Fulfilled or Cancelled, the other person's name and phone
 * stay visible for 30 days. After 30 days, only the basic medical record stays
 * (date, blood group, hospital, status).
 *
 * Implemented dynamically on client without requiring paid cloud cron jobs.
 */
object PrivacyRuleHelper {

    /**
     * Determines whether contact details (name and phone) should remain visible.
     * Active requests (completedAt == null) are always visible.
     * Completed requests are visible only within 30 days of completion.
     */
    fun isContactVisible(completedAt: Long?): Boolean {
        if (completedAt == null || completedAt <= 0L) {
            return true // Request is active, contact is visible to accepted parties
        }
        val elapsed = System.currentTimeMillis() - completedAt
        return elapsed <= AppConstants.PRIVACY_RETENTION_MILLIS
    }

    /**
     * Calculates the number of days remaining before contact details are automatically hidden.
     */
    fun getDaysRemaining(completedAt: Long?): Long {
        if (completedAt == null || completedAt <= 0L) return AppConstants.PRIVACY_RETENTION_DAYS
        val elapsed = System.currentTimeMillis() - completedAt
        val remainingMillis = AppConstants.PRIVACY_RETENTION_MILLIS - elapsed
        return if (remainingMillis > 0L) {
            remainingMillis / AppConstants.MILLIS_IN_A_DAY
        } else {
            0L
        }
    }

    /**
     * Checks if a given timestamp falls within the last 30 days.
     * Used for the default "Last 30 days" history filter.
     */
    fun isWithinLast30Days(timestamp: Long): Boolean {
        if (timestamp <= 0L) return false
        val elapsed = System.currentTimeMillis() - timestamp
        return elapsed in 0L..AppConstants.PRIVACY_RETENTION_MILLIS
    }
}

