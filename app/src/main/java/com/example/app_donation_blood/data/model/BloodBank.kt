package com.example.app_donation_blood.data.model

data class BloodBank(
    val id: String = "",
    val name: String = "",
    val address: String = "",
    val city: String = "",
    val phone: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val operatingHours: String = "Open 24/7",
    val isVerified: Boolean = true,
    val availableBloodGroups: List<String> = emptyList(),
    val notes: String = ""
) {
    fun toMap(): Map<String, Any> {
        return mapOf(
            "id" to id,
            "name" to name,
            "address" to address,
            "city" to city,
            "phone" to phone,
            "latitude" to latitude,
            "longitude" to longitude,
            "operatingHours" to operatingHours,
            "isVerified" to isVerified,
            "availableBloodGroups" to availableBloodGroups,
            "notes" to notes
        )
    }
}

