package com.example.app_donation_blood.data.model

data class BloodRequest(
    val requestId: String = "",
    val patientUid: String = "",
    val patientName: String = "",
    val contactPhone: String = "",
    val city: String = "",
    val hospital: String = "",
    val bloodGroup: String = "",
    val unitsNeeded: Int = 1,
    val urgency: String = URGENCY_NORMAL,
    val neededByDate: Long = 0L,
    val neededByDateFormatted: String = "",
    val additionalNotes: String = "",
    val status: String = STATUS_OPEN,
    val donorUid: String? = null,
    val donorName: String? = null,
    val donorPhone: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null,
    val latitude: Double? = null,
    val longitude: Double? = null
) {
    companion object {
        const val URGENCY_NORMAL = "Normal"
        const val URGENCY_EMERGENCY = "Emergency"

        const val STATUS_OPEN = "Open"
        const val STATUS_ACCEPTED = "Donor Accepted"
        const val STATUS_FULFILLED = "Fulfilled"
        const val STATUS_CANCELLED = "Cancelled"
    }

    fun toMap(): Map<String, Any?> {
        return mapOf(
            "requestId" to requestId,
            "patientUid" to patientUid,
            "patientName" to patientName,
            "contactPhone" to contactPhone,
            "city" to city,
            "hospital" to hospital,
            "bloodGroup" to bloodGroup,
            "unitsNeeded" to unitsNeeded,
            "urgency" to urgency,
            "neededByDate" to neededByDate,
            "neededByDateFormatted" to neededByDateFormatted,
            "additionalNotes" to additionalNotes,
            "status" to status,
            "donorUid" to donorUid,
            "donorName" to donorName,
            "donorPhone" to donorPhone,
            "createdAt" to createdAt,
            "completedAt" to completedAt,
            "latitude" to latitude,
            "longitude" to longitude
        )
    }
}

