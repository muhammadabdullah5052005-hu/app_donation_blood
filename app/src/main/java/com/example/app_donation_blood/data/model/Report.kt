package com.example.app_donation_blood.data.model

data class Report(
    val reportId: String = "",
    val reporterUid: String = "",
    val reporterName: String = "",
    val targetType: String = TARGET_REQUEST, // "request" or "user"
    val targetId: String = "",
    val targetSummary: String = "",
    val reason: String = "",
    val description: String = "",
    val status: String = STATUS_PENDING, // "Pending" or "Resolved"
    val createdAt: Long = System.currentTimeMillis(),
    val resolvedAt: Long? = null
) {
    companion object {
        const val TARGET_REQUEST = "request"
        const val TARGET_USER = "user"

        const val STATUS_PENDING = "Pending"
        const val STATUS_RESOLVED = "Resolved"
    }

    fun toMap(): Map<String, Any?> {
        return mapOf(
            "reportId" to reportId,
            "reporterUid" to reporterUid,
            "reporterName" to reporterName,
            "targetType" to targetType,
            "targetId" to targetId,
            "targetSummary" to targetSummary,
            "reason" to reason,
            "description" to description,
            "status" to status,
            "createdAt" to createdAt,
            "resolvedAt" to resolvedAt
        )
    }
}

