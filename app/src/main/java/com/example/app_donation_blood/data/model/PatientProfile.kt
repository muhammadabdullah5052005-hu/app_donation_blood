package com.example.app_donation_blood.data.model

data class PatientProfile(
    val uid: String = "",
    val name: String = "",
    val phone: String = "",
    val city: String = "",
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
            "latitude" to latitude,
            "longitude" to longitude,
            "createdAt" to createdAt
        )
    }
}

