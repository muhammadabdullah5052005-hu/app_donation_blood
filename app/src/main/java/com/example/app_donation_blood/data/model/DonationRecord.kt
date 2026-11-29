package com.example.app_donation_blood.data.model

data class DonationRecord(
    val donationId: String = "",
    val donorUid: String = "",
    val hospital: String = "",
    val city: String = "",
    val bloodGroup: String = "",
    val unitsDonated: Int = 1,
    val donationDate: Long = System.currentTimeMillis(),
    val donationDateFormatted: String = "",
    val notes: String = "",
    val requestId: String? = null,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun toMap(): Map<String, Any?> {
        return mapOf(
            "donationId" to donationId,
            "donorUid" to donorUid,
            "hospital" to hospital,
            "city" to city,
            "bloodGroup" to bloodGroup,
            "unitsDonated" to unitsDonated,
            "donationDate" to donationDate,
            "donationDateFormatted" to donationDateFormatted,
            "notes" to notes,
            "requestId" to requestId,
            "createdAt" to createdAt
        )
    }
}

