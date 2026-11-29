package com.example.app_donation_blood.data.model

data class NotificationItem(
    val notificationId: String = "",
    val recipientUid: String = "",
    val title: String = "",
    val message: String = "",
    val type: String = TYPE_INFO,
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false,
    val relatedId: String? = null
) {
    companion object {
        const val TYPE_DONOR_ACCEPTED = "DONOR_ACCEPTED"
        const val TYPE_COMMITMENT_CANCELLED = "COMMITMENT_CANCELLED"
        const val TYPE_REQUEST_FULFILLED = "REQUEST_FULFILLED"
        const val TYPE_EMERGENCY_REQUEST = "EMERGENCY_REQUEST"
        const val TYPE_ANNOUNCEMENT = "ANNOUNCEMENT"
        const val TYPE_INFO = "INFO"
    }

    fun toMap(): Map<String, Any?> {
        return mapOf(
            "notificationId" to notificationId,
            "recipientUid" to recipientUid,
            "title" to title,
            "message" to message,
            "type" to type,
            "timestamp" to timestamp,
            "isRead" to isRead,
            "relatedId" to relatedId
        )
    }
}

