package com.example.app_donation_blood.data.model

data class DonorProfile(
    val uid: String = "",
    val name: String = "",
    val phone: String = "",
    val city: String = "",
    val bloodGroup: String = "",
    val age: Int = 0,
    val weightKg: Double = 0.0,
    val isAvailable: Boolean = true,
    val lastDonationTimestamp: Long = 0L,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun toMap(): Map<String, Any> {
        return mapOf(
            "uid" to uid,
            "name" to name,
            "phone" to phone,
            "city" to city,
            "bloodGroup" to bloodGroup,
            "age" to age,
            "weightKg" to weightKg,
            "isAvailable" to isAvailable,
            "lastDonationTimestamp" to lastDonationTimestamp,
            "latitude" to latitude,
            "longitude" to longitude,
            "createdAt" to createdAt
        )
    }
}

