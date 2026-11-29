package com.example.app_donation_blood.utils

object  AppConstants {
    // Eligibility interval in days following a donation before a donor can donate again
    // Kept in this single constant so it is easily modified for regional policy changes
    const val ELIGIBILITY_INTERVAL_DAYS = 90L

    // Milliseconds per day constant for accurate countdown calculation
    const val MILLIS_IN_A_DAY = 86400000L // 24 * 60 * 60 * 1000

    // 30-day privacy retention interval for contact details following request fulfillment/cancellation
    const val PRIVACY_RETENTION_DAYS = 30L
    const val PRIVACY_RETENTION_MILLIS = PRIVACY_RETENTION_DAYS * MILLIS_IN_A_DAY
}

